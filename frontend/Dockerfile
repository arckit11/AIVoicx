FROM node:20-alpine AS build
WORKDIR /app
ARG VITE_CORE_BASE_URL=http://localhost:8080
ARG VITE_EXECUTION_BASE_URL=http://localhost:8083/api/execution/commerce
ARG VITE_API_BASE_URL=http://localhost:8080/api/v1
ARG VITE_PRODUCTS_BASE_URL=
ENV VITE_CORE_BASE_URL=$VITE_CORE_BASE_URL
ENV VITE_EXECUTION_BASE_URL=$VITE_EXECUTION_BASE_URL
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
ENV VITE_PRODUCTS_BASE_URL=$VITE_PRODUCTS_BASE_URL
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
