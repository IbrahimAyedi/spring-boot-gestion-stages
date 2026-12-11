FROM node:24.19.0-bookworm-slim AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY index.html vite.config.js ./
COPY public/ public/
COPY src/ src/
RUN VITE_BACKEND_URL='' npm run build

FROM nginx:1.30-alpine
COPY --from=build /build/dist/ /usr/share/nginx/html/admin/
COPY nginx.conf /etc/nginx/conf.d/default.conf
