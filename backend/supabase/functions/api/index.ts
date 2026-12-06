import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient, type SupabaseClient } from "@supabase/supabase-js";
import bcrypt from "bcryptjs";

const MAX_SAVE_LENGTH = 65536;
const DEFAULT_JWT_EXPIRATION_MS = 86400000;

const corsHeaders: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS",
  "Access-Control-Allow-Headers": "Authorization, Content-Type, Accept, apikey, x-client-info",
  "Access-Control-Max-Age": "86400",
};

interface AuthUser {
  id: number;
  username: string;
}

interface ScoreRow {
  id: number;
  score: number;
  created_at: string;
}

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      ...corsHeaders,
      "Content-Type": "application/json",
    },
  });
}

function errorResponse(message: string, status: number): Response {
  return jsonResponse({ message }, status);
}

function noContentResponse(): Response {
  return new Response(null, {
    status: 204,
    headers: corsHeaders,
  });
}

function resolveServiceKey(): string {
  const secretKeysRaw = Deno.env.get("SUPABASE_SECRET_KEYS");
  if (secretKeysRaw) {
    try {
      const parsed = JSON.parse(secretKeysRaw) as Record<string, string>;
      const def = parsed?.default;
      if (def) {
        const maybeEnv = Deno.env.get(def);
        if (maybeEnv) return maybeEnv;
        if (def.startsWith("sb_secret_") || def.includes(".")) return def;
      }
    } catch {
      // Fallback to legacy SUPABASE_SERVICE_ROLE_KEY below.
    }
  }
  const legacy = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  if (!legacy) {
    throw new Error("Missing Supabase service key");
  }
  return legacy;
}

function getAdminClient(): { client: SupabaseClient; serviceKey: string } {
  const url = Deno.env.get("SUPABASE_URL") ?? "";
  if (!url) {
    throw new Error("Missing SUPABASE_URL");
  }
  const serviceKey = resolveServiceKey();
  const client = createClient(url, serviceKey, {
    auth: {
      persistSession: false,
      autoRefreshToken: false,
    },
  });
  return { client, serviceKey };
}

function base64UrlEncode(bytes: Uint8Array): string {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function base64UrlDecode(input: string): Uint8Array {
  const padded = input.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat((4 - (input.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

async function getJwtHmacKey(serviceKey: string): Promise<CryptoKey> {
  const encoder = new TextEncoder();
  const configured = Deno.env.get("APP_JWT_SECRET");
  let keyBytes: Uint8Array;
  if (configured && configured.length >= 32) {
    keyBytes = encoder.encode(configured);
  } else {
    const digest = await crypto.subtle.digest(
      "SHA-256",
      encoder.encode(`blasphemeows:jwt-hs256:v1:${serviceKey}`),
    );
    keyBytes = new Uint8Array(digest);
  }
  return await crypto.subtle.importKey(
    "raw",
    keyBytes,
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign", "verify"],
  );
}

async function signJwt(userId: number, username: string, serviceKey: string): Promise<string> {
  const ttlEnv = Number(Deno.env.get("JWT_EXPIRATION_MS") ?? String(DEFAULT_JWT_EXPIRATION_MS));
  const ttlMs = Number.isFinite(ttlEnv) && ttlEnv > 0 ? ttlEnv : DEFAULT_JWT_EXPIRATION_MS;
  const nowSec = Math.floor(Date.now() / 1000);
  const expSec = nowSec + Math.floor(ttlMs / 1000);

  const encoder = new TextEncoder();
  const headerB64 = base64UrlEncode(encoder.encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
  const payloadB64 = base64UrlEncode(
    encoder.encode(JSON.stringify({ sub: username, uid: userId, iat: nowSec, exp: expSec })),
  );
  const signingInput = `${headerB64}.${payloadB64}`;

  const key = await getJwtHmacKey(serviceKey);
  const sig = await crypto.subtle.sign("HMAC", key, encoder.encode(signingInput));
  return `${signingInput}.${base64UrlEncode(new Uint8Array(sig))}`;
}

async function authenticateRequest(
  req: Request,
  client: SupabaseClient,
  serviceKey: string,
): Promise<AuthUser | null> {
  const authHeader = req.headers.get("Authorization") ?? req.headers.get("authorization");
  if (!authHeader || !authHeader.startsWith("Bearer ")) {
    return null;
  }
  const token = authHeader.slice(7).trim();
  const parts = token.split(".");
  if (parts.length !== 3) {
    return null;
  }

  try {
    const decoder = new TextDecoder();
    const header = JSON.parse(decoder.decode(base64UrlDecode(parts[0]))) as { alg?: string };
    if (header.alg !== "HS256") {
      return null;
    }

    const key = await getJwtHmacKey(serviceKey);
    const encoder = new TextEncoder();
    const signingInput = encoder.encode(`${parts[0]}.${parts[1]}`);
    const signature = base64UrlDecode(parts[2]);
    const validSig = await crypto.subtle.verify("HMAC", key, signature, signingInput);
    if (!validSig) {
      return null;
    }

    const claims = JSON.parse(decoder.decode(base64UrlDecode(parts[1]))) as {
      sub?: unknown;
      uid?: unknown;
      exp?: unknown;
    };
    const nowSec = Math.floor(Date.now() / 1000);
    if (typeof claims.exp !== "number" || claims.exp <= nowSec) {
      return null;
    }
    if (typeof claims.sub !== "string" || claims.sub.length === 0) {
      return null;
    }
    if (typeof claims.uid !== "number" || !Number.isInteger(claims.uid) || claims.uid <= 0) {
      return null;
    }

    const { data, error } = await client
      .from("users")
      .select("id, username")
      .eq("id", claims.uid)
      .maybeSingle();

    if (error || !data || data.username !== claims.sub) {
      return null;
    }
    return { id: data.id as number, username: data.username as string };
  } catch {
    return null;
  }
}

async function parseJsonBody(req: Request): Promise<{ ok: true; data: unknown } | { ok: false; response: Response }> {
  try {
    const data = await req.json();
    return { ok: true, data };
  } catch {
    return { ok: false, response: errorResponse("Invalid JSON body", 400) };
  }
}

function validateAuthPayload(
  raw: unknown,
): { ok: true; username: string; password: string } | { ok: false; message: string } {
  if (typeof raw !== "object" || raw === null || Array.isArray(raw)) {
    return { ok: false, message: "Validation failed" };
  }
  const obj = raw as Record<string, unknown>;
  if (typeof obj.username !== "string" || obj.username.trim().length === 0) {
    return { ok: false, message: "username: must not be blank" };
  }
  if (obj.username.length < 3 || obj.username.length > 50) {
    return { ok: false, message: "username: size must be between 3 and 50" };
  }
  const trimmedUsername = obj.username.trim();
  if (trimmedUsername.length < 3 || trimmedUsername.length > 50) {
    return { ok: false, message: "username: size must be between 3 and 50" };
  }
  if (typeof obj.password !== "string" || obj.password.trim().length === 0) {
    return { ok: false, message: "password: must not be blank" };
  }
  if (obj.password.length < 6 || obj.password.length > 100) {
    return { ok: false, message: "password: size must be between 6 and 100" };
  }
  return { ok: true, username: trimmedUsername, password: obj.password };
}

function formatScoreResponse(row: ScoreRow, username: string) {
  return {
    id: row.id,
    username,
    score: row.score,
    createdAt: row.created_at,
  };
}

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method === "OPTIONS") {
    return noContentResponse();
  }

  try {
    const url = new URL(req.url);
    const route = url.pathname.replace(/^(?:\/functions\/v1)?\/api(?=\/|$)/, "") || "/";

    if (req.method === "GET" && (route === "/health" || route === "/actuator/health")) {
      return jsonResponse({ status: "UP" });
    }

    const { client, serviceKey } = getAdminClient();

    if (req.method === "POST" && route === "/auth/register") {
      const parsed = await parseJsonBody(req);
      if (!parsed.ok) return parsed.response;
      const validated = validateAuthPayload(parsed.data);
      if (!validated.ok) return errorResponse(validated.message, 400);

      const { data: existing, error: lookupErr } = await client
        .from("users")
        .select("id")
        .eq("username", validated.username)
        .maybeSingle();

      if (lookupErr) {
        console.error("register lookup error:", lookupErr);
        return errorResponse("Database error", 500);
      }
      if (existing) {
        return errorResponse("Username already taken", 409);
      }

      const passwordHash = bcrypt.hashSync(validated.password, 10);
      const { data: created, error: insertErr } = await client
        .from("users")
        .insert({ username: validated.username, password: passwordHash })
        .select("id, username")
        .single();

      if (insertErr) {
        if (insertErr.code === "23505") {
          return errorResponse("Username already taken", 409);
        }
        console.error("register insert error:", insertErr);
        return errorResponse("Database error", 500);
      }

      const token = await signJwt(created.id as number, created.username as string, serviceKey);
      return jsonResponse({ token, username: created.username });
    }

    if (req.method === "POST" && route === "/auth/login") {
      const parsed = await parseJsonBody(req);
      if (!parsed.ok) return parsed.response;
      const validated = validateAuthPayload(parsed.data);
      if (!validated.ok) return errorResponse(validated.message, 400);

      const { data: user, error: lookupErr } = await client
        .from("users")
        .select("id, username, password")
        .eq("username", validated.username)
        .maybeSingle();

      if (lookupErr) {
        console.error("login lookup error:", lookupErr);
        return errorResponse("Database error", 500);
      }
      if (!user || !bcrypt.compareSync(validated.password, user.password as string)) {
        return errorResponse("Invalid credentials", 401);
      }

      const token = await signJwt(user.id as number, user.username as string, serviceKey);
      return jsonResponse({ token, username: user.username });
    }

    if (req.method === "GET" && route === "/leaderboard") {
      const rawLimit = Number(url.searchParams.get("limit") ?? "10");
      const limit = Number.isFinite(rawLimit) ? Math.trunc(rawLimit) : 10;
      const safeLimit = Math.min(Math.max(limit, 1), 100);

      const { data, error } = await client
        .from("scores")
        .select("id, score, created_at, users!inner(username)")
        .order("score", { ascending: false })
        .order("created_at", { ascending: true })
        .limit(safeLimit);

      if (error) {
        console.error("leaderboard query error:", error);
        return errorResponse("Database error", 500);
      }

      const result = (data ?? []).map((row) => {
        const usersRel = row.users as { username: string } | { username: string }[];
        const uname = Array.isArray(usersRel) ? usersRel[0]?.username : usersRel?.username;
        return formatScoreResponse(
          {
            id: row.id as number,
            score: row.score as number,
            created_at: row.created_at as string,
          },
          uname ?? "",
        );
      });
      return jsonResponse(result);
    }

    // All routes below require a valid Bearer JWT.
    const authUser = await authenticateRequest(req, client, serviceKey);
    if (!authUser) {
      return errorResponse("Unauthorized", 401);
    }

    if (req.method === "POST" && route === "/scores") {
      const parsed = await parseJsonBody(req);
      if (!parsed.ok) return parsed.response;
      const body = parsed.data as Record<string, unknown>;
      if (
        typeof body !== "object" ||
        body === null ||
        Array.isArray(body) ||
        typeof body.score !== "number" ||
        !Number.isSafeInteger(body.score) ||
        body.score < 0
      ) {
        return errorResponse("score: must be >= 0", 400);
      }

      const delta = body.score;
      for (let attempt = 0; attempt < 3; attempt++) {
        const { data: existing, error: selErr } = await client
          .from("scores")
          .select("id, score, created_at")
          .eq("user_id", authUser.id)
          .maybeSingle();

        if (selErr) {
          console.error("scores select error:", selErr);
          return errorResponse("Database error", 500);
        }

        if (existing) {
          const nextScore = (existing.score as number) + delta;
          const { data: updated, error: updErr } = await client
            .from("scores")
            .update({ score: nextScore })
            .eq("id", existing.id)
            .eq("score", existing.score)
            .select("id, score, created_at")
            .maybeSingle();

          if (updErr) {
            console.error("scores update error:", updErr);
            return errorResponse("Database error", 500);
          }
          if (updated) {
            return jsonResponse(formatScoreResponse(updated as ScoreRow, authUser.username));
          }
          continue;
        }

        const { data: inserted, error: insErr } = await client
          .from("scores")
          .insert({ user_id: authUser.id, score: delta })
          .select("id, score, created_at")
          .single();

        if (insErr) {
          if (insErr.code === "23505") {
            continue;
          }
          console.error("scores insert error:", insErr);
          return errorResponse("Database error", 500);
        }
        return jsonResponse(formatScoreResponse(inserted as ScoreRow, authUser.username));
      }

      return errorResponse("Score update conflict, please retry", 409);
    }

    if (req.method === "GET" && route === "/scores/me") {
      const { data, error } = await client
        .from("scores")
        .select("id, score, created_at")
        .eq("user_id", authUser.id)
        .order("created_at", { ascending: false });

      if (error) {
        console.error("myScores query error:", error);
        return errorResponse("Database error", 500);
      }

      const result = (data ?? []).map((row) =>
        formatScoreResponse(row as ScoreRow, authUser.username),
      );
      return jsonResponse(result);
    }

    if (route === "/game-save") {
      if (req.method === "GET") {
        const { data, error } = await client
          .from("game_saves")
          .select("save_data")
          .eq("user_id", authUser.id)
          .maybeSingle();

        if (error) {
          console.error("game-save load error:", error);
          return errorResponse("Database error", 500);
        }
        if (!data) {
          return noContentResponse();
        }
        try {
          const parsedSave = JSON.parse(data.save_data as string);
          return jsonResponse(parsedSave);
        } catch {
          return errorResponse("Stored save data is invalid", 500);
        }
      }

      if (req.method === "PUT") {
        const parsed = await parseJsonBody(req);
        if (!parsed.ok) return parsed.response;
        if (typeof parsed.data !== "object" || parsed.data === null || Array.isArray(parsed.data)) {
          return errorResponse("Save data must be a JSON object", 400);
        }

        const serialized = JSON.stringify(parsed.data);
        if (serialized.length > MAX_SAVE_LENGTH) {
          return errorResponse("Save data is too large", 413);
        }

        const { error } = await client
          .from("game_saves")
          .upsert(
            {
              user_id: authUser.id,
              save_data: serialized,
              updated_at: new Date().toISOString(),
            },
            { onConflict: "user_id" },
          );

        if (error) {
          console.error("game-save upsert error:", error);
          return errorResponse("Database error", 500);
        }

        return new Response(serialized, {
          status: 200,
          headers: {
            ...corsHeaders,
            "Content-Type": "application/json",
          },
        });
      }

      if (req.method === "DELETE") {
        const { error } = await client
          .from("game_saves")
          .delete()
          .eq("user_id", authUser.id);

        if (error) {
          console.error("game-save delete error:", error);
          return errorResponse("Database error", 500);
        }
        return noContentResponse();
      }
    }

    return errorResponse("Not found", 404);
  } catch (err) {
    console.error("Unhandled error:", err);
    return errorResponse("Internal server error", 500);
  }
});
