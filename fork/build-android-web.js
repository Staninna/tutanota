/**
 * fork: builds only the web part of the Android Mail app, the same way android.js does, so Gradle
 * can build the fdroid flavor afterwards:
 *
 *   node fork/build-android-web.js [debug|release]
 *   cd app-android && ./gradlew :app:assembleFdroidRelease
 *
 * android.js always runs the tutao (Play) flavor and needs a Gradle signing key; the fork signs in CI.
 */
import "../buildSrc/ts6-preload.js"
import fs from "node:fs/promises"
import path from "node:path"
import { prepareMobileBuild } from "../buildSrc/prepareMobileBuild.js"
import { getTutanotaAppVersion, measure } from "../buildSrc/buildUtils.js"
import { buildDirForApp, runDevBuild } from "../buildSrc/DevBuild.js"

const { buildWebapp } = await import("../buildSrc/buildWebapp.js")

const buildType = process.argv[2] ?? "release"
const app = "mail"

if (buildType === "debug") {
	await runDevBuild({
		stage: "prod",
		host: null,
		desktop: false,
		clean: false,
		watch: false,
		serve: false,
		networkDebugging: false,
		app,
		shadowDomAppRoot: null,
	})
} else {
	await buildWebapp({
		version: await getTutanotaAppVersion(),
		stage: "prod",
		host: null,
		minify: true,
		projectDir: path.resolve("."),
		measure,
		app,
		mobileBuild: true,
	})
}

await prepareMobileBuild({ app })
await fs.rm(`${buildDirForApp(app)}/app-android`, { recursive: true, force: true })
console.log("fork: web build for the Android Mail app is ready")
