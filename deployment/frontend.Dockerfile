FROM node:22-alpine AS build
WORKDIR /src
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ .
RUN npm run build -- --output-path=dist/container \
    && if [ -d dist/container/browser ]; then mv dist/container/browser /site; else mv dist/container /site; fi

FROM nginx:alpine
COPY deployment/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /site /usr/share/nginx/html
