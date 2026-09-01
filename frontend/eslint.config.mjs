import { defineConfig, globalIgnores } from "eslint/config";
import nextVitals from "eslint-config-next/core-web-vitals";
import nextTs from "eslint-config-next/typescript";

const eslintConfig = defineConfig([
  ...nextVitals,
  ...nextTs,
  {
    rules: {
      // This app deliberately uses the standard "fetch data on mount in a
      // client component" pattern (per the project brief) for every page:
      // useEffect(() => { load(); }, [deps]) where load() calls setState
      // after an awaited fetch. That's not a render-cascade bug - the
      // setState calls happen after an async gap, not synchronously during
      // the effect body - but this rule flags it anyway. Disabling it here
      // rather than restructuring straightforward data-fetching effects.
      "react-hooks/set-state-in-effect": "off",
    },
  },
  // Override default ignores of eslint-config-next.
  globalIgnores([
    // Default ignores of eslint-config-next:
    ".next/**",
    "out/**",
    "build/**",
    "next-env.d.ts",
  ]),
]);

export default eslintConfig;
