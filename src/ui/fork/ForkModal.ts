/**
 * fork: tells the native shell (src/applications/mail-app/fork/ForkShell.ts) that the modal layer
 * rendered, so the native bars dim while a dialog or menu is open. A dialog opening or
 * closing only redraws the modal, not the views whose markers send the shell state, so the modal
 * reports it itself. Lives in src/ui because Modal can't import from src/applications.
 */
import { EnvProvider } from "../../platform-kit/app-env"

EnvProvider.assertMainOrNodeBoot()

let listener: (() => unknown) | null = null

/** The native shell listens here; null stops listening. */
export function onForkModalRender(callback: (() => unknown) | null) {
	listener = callback
}

/** Called by Modal on every render. */
export function forkModalRendered() {
	listener?.()
}
