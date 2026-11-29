const { spawnSync } = require("node:child_process");
const { readFileSync } = require("node:fs");
const { parseEnv } = require("node:util");

function parseDatabaseUrl(value, key) {
    try {
        const url = new URL(value);
        if (["postgresql:", "postgres:"].includes(url.protocol)
            && url.hostname && url.pathname.length > 1 && url.username && url.password) {
            return url;
        }
    } catch {
        // Report the variable name without exposing its value.
    }
    throw new Error(`${key} in .env.local must contain a PostgreSQL connection URL with credentials.`);
}

function migrate() {
    const settings = parseEnv(readFileSync(".env.local", "utf8"));
    const direct = parseDatabaseUrl(settings.DATABASE_URL_UNPOOLED, "DATABASE_URL_UNPOOLED");
    const app = parseDatabaseUrl(settings.DATABASE_URL, "DATABASE_URL");
    if (direct.hostname.split(".")[0].endsWith("-pooler")) {
        throw new Error("DATABASE_URL_UNPOOLED must use a direct connection.");
    }
    if (app.hostname.replace(/-pooler(?=\.)/, "") !== direct.hostname
        || app.pathname !== direct.pathname
        || (app.port || "5432") !== (direct.port || "5432")) {
        throw new Error("DATABASE_URL and DATABASE_URL_UNPOOLED must target the same database.");
    }

    const result = spawnSync("mvn", ["flyway:migrate"], {
        stdio: "inherit",
        env: {
            ...process.env,
            FLYWAY_URL: `jdbc:postgresql://${direct.host}${direct.pathname}${direct.search}`,
            FLYWAY_USER: decodeURIComponent(direct.username),
            FLYWAY_PASSWORD: decodeURIComponent(direct.password),
        },
    });
    if (result.error) throw result.error;
    process.exitCode = result.status ?? 1;
}

try {
    migrate();
} catch (error) {
    console.error(error.message);
    process.exitCode = 1;
}
