FROM node:20-alpine
 
# Set working directory
WORKDIR /app
 
# Copy package.json and package-lock.json (if exists)
COPY package*.json ./

# Install dependencies
RUN yarn install
# Copy source code
COPY . .
 
# Expose Vite dev server port
EXPOSE 5173
 
# Run Vite dev server with host 0.0.0.0 for external access
CMD ["npm", "run", "dev", "--", "--host", "0.0.0.0"]


#  --------------------------OR----------------------------------------------------


# FROM node:20-alpine

# # Set working directory
# WORKDIR /app

# # Copy package.json and package-lock.json (if exists)
# COPY package*.json ./

# # Use Rocket Software Artifactory as npm registry
# RUN npm config set registry https://wal-artifactory.rocketsoftware.com:443/artifactory/amc-npm-virtual-central-wal/

# # Install dependencies
# RUN npm install --include=dev

# # Copy source code
# COPY . .

# # Expose Vite dev server port
# EXPOSE 5173

# # Run Vite dev server with host 0.0.0.0 for external access
# CMD ["npm", "run", "dev", "--", "--host", "0.0.0.0"]