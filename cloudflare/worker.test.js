// Local test entrypoint: delegates all application routes to the existing Worker.
// The DO binding is exposed only for isolated tests; OAuth handlers are not wired
// to it yet. That integration is intentionally a separate implementation step.
import worker from "./worker.js";
export { OAuthAtomicState } from "./oauth-atomic-state.js";

export default {
  fetch(request, env, ctx) {
    return worker.fetch(request, env, ctx);
  },
};
