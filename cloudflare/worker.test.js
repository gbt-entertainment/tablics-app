// Local test entrypoint: delegates all application routes to the existing Worker.
// OAuth handlers use the isolated SQLite DO binding in this local Worker.
import worker from "./worker.js";
export { OAuthAtomicState } from "./oauth-atomic-state.js";

export default {
  fetch(request, env, ctx) {
    return worker.fetch(request, env, ctx);
  },
};
