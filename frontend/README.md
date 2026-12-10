# React + Vite

This template provides a minimal setup to get React working in Vite with HMR and some ESLint rules.

## Local CSR student management

Start the Spring Boot application with the existing Windows `GestionStages` task, sign in as
`ADMIN` at `http://localhost:8081/login`, then open `http://localhost:5173`. Keep `localhost`
as the hostname for both URLs so the browser can send the same session cookie through Vite's
`/api` proxy to port 8081. The proxy does not handle the Spring login page.

Student creation requests obtain a token from `GET /api/csrf`, then send it in the returned
header with the same-origin session cookie. Spring Security CSRF remains enabled. The page
shows the student count only after the API list has loaded successfully; after a confirmed
HTTP 201 creation, it reloads the list.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Oxc](https://oxc.rs)
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/)

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the ESLint configuration

If you are developing a production application, we recommend using TypeScript with type-aware lint rules enabled. Check out the [TS template](https://github.com/vitejs/vite/tree/main/packages/create-vite/template-react-ts) for information on how to integrate TypeScript and [`typescript-eslint`](https://typescript-eslint.io) in your project.
