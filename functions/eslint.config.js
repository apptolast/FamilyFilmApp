// ESLint flat config (eslint >= 9). Replaces the old .eslintrc.js.
const js = require("@eslint/js");
const tsPlugin = require("@typescript-eslint/eslint-plugin");
const globals = require("globals");
const {defineConfig, globalIgnores} = require("eslint/config");

module.exports = defineConfig([
  globalIgnores(["lib/**", "generated/**"]),
  {
    files: ["src/**/*.ts"],
    extends: [js.configs.recommended, tsPlugin.configs["flat/recommended"]],
    languageOptions: {
      globals: globals.node,
      sourceType: "module",
      parserOptions: {
        project: ["tsconfig.json"],
        tsconfigRootDir: __dirname,
      },
    },
    rules: {
      "quotes": ["error", "double"],
      "indent": ["error", 2],
      "@typescript-eslint/no-unused-vars": ["error", {argsIgnorePattern: "^_"}],
    },
  },
]);
