# SSL Certificate Fix for API Subdomain - Deployment Guide

## Problem Summary

The website `deklarantlar.uz` works fine with SSL, but the API calls to `https://api.deklarantlar.uz/auth/login` are failing with SSL certificate error `net::ERR_CERT_COMMON_NAME_INVALID`. This happens because:

1. The main domain `deklarantlar.uz` has SSL configured
2. The API subdomain `api.deklarantlar.uz` doesn't have a proper nginx server block with SSL configuration
3. The SSL certificate may not cover the `api.deklarantlar.uz` subdomain

## Solution Overview

We need to:
1. Ensure the SSL certificate covers both `deklarantlar.uz` and `api.deklarantlar.uz`
2. Add a proper nginx server block for the API subdomain
3. Configure the API subdomain to proxy requests to the Spring Boot backend

## Step-by-Step Fix

### Step 1: Check Current SSL Certificate

First, check if your current SSL certificate covers the API subdomain:

```bash
# Check the certificate details
openssl x509 -in /etc/letsencrypt/live/deklarantlar.uz/fullchain.pem -text -noout | grep -A 10 "Subject Alternative Name"
```

If the output doesn't include `api.deklarantlar.uz`, you need to update your certificate.

### Step 2: Update SSL Certificate (if needed)

If you're using Let's Encrypt with Certbot:

```bash
# Stop nginx temporarily
sudo systemctl stop nginx

# Update certificate to include the API subdomain
sudo certbot certonly --standalone -d deklarantlar.uz -d www.deklarantlar.uz -d api.deklarantlar.uz

# Or if you want to expand existing certificate
sudo certbot certonly --expand -d deklarantlar.uz -d www.deklarantlar.uz -d api.deklarantlar.uz

# Start nginx
sudo systemctl start nginx
```

### Step 3: Update DNS Records

Make sure your DNS has an A record for `api.deklarantlar.uz` pointing to your server's IP address:

```
Type: A
Name: api
Value: YOUR_SERVER_IP
TTL: 300 (or your preferred TTL)
```

### Step 4: Deploy New Nginx Configuration

1. **Backup your current nginx configuration:**
```bash
sudo cp /etc/nginx/sites-available/deklarantlar.uz /etc/nginx/sites-available/deklarantlar.uz.backup
```

2. **Copy the new configuration:**
```bash
# Copy the nginx-complete-config.conf to your server
sudo cp nginx-complete-config.conf /etc/nginx/sites-available/deklarantlar.uz
```

3. **Update the paths in the configuration file:**
   - Update SSL certificate paths (lines 31-32 and 120-121)
   - Update frontend build directory path (line 39)
   - Verify backend proxy target (line 139 - should point to your Spring Boot app)

4. **Test the configuration:**
```bash
sudo nginx -t
```

5. **Apply the configuration:**
```bash
sudo systemctl reload nginx
```

### Step 5: Verify Backend is Running

Make sure your Spring Boot application is running on port 8080:

```bash
# Check if the backend is running
sudo netstat -tulpn | grep :8080

# Or check with curl
curl http://localhost:8080/auth/login
```

If the backend is not running, start it:

```bash
cd /path/to/your/backend
java -jar app.jar
```

### Step 6: Test the Fix

1. **Test API subdomain SSL:**
```bash
curl -I https://api.deklarantlar.uz/auth/login
```

2. **Test from browser:**
   - Open browser developer tools (F12)
   - Go to `https://deklarantlar.uz`
   - Try to login
   - Check Network tab for any SSL errors

3. **Test direct API call:**
```bash
curl -X POST https://api.deklarantlar.uz/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"testpass"}'
```

## Configuration File Details

The new `nginx-complete-config.conf` includes:

### Main Website Server Block
- Handles `deklarantlar.uz` and `www.deklarantlar.uz`
- Serves the React frontend
- Handles certificate verification routes
- Redirects HTTP to HTTPS

### API Subdomain Server Block
- Handles `api.deklarantlar.uz`
- Proxies all requests to Spring Boot backend on `localhost:8080`
- Includes proper CORS headers
- Handles SSL termination
- Redirects HTTP to HTTPS

## Important Notes

1. **SSL Certificate Coverage**: The certificate MUST cover both domains. You can use:
   - Wildcard certificate (`*.deklarantlar.uz`)
   - SAN certificate with multiple domains
   - Separate certificates (not recommended)

2. **Firewall**: Make sure your server firewall allows:
   - Port 80 (HTTP)
   - Port 443 (HTTPS)
   - Port 8080 (for backend, if accessed directly)

3. **Backend Configuration**: Your Spring Boot app should run on `localhost:8080` and accept connections from nginx proxy.

## Troubleshooting

### If SSL still doesn't work:

1. **Check certificate validity:**
```bash
openssl s_client -connect api.deklarantlar.uz:443 -servername api.deklarantlar.uz
```

2. **Check nginx error logs:**
```bash
sudo tail -f /var/log/nginx/error.log
sudo tail -f /var/log/nginx/api.deklarantlar.error.log
```

3. **Check if DNS is propagated:**
```bash
nslookup api.deklarantlar.uz
dig api.deklarantlar.uz
```

### If backend connection fails:

1. **Check backend logs:**
```bash
# If running as service
sudo journalctl -u your-backend-service -f

# If running directly
tail -f /path/to/backend/logs/application.log
```

2. **Test backend directly:**
```bash
curl http://localhost:8080/auth/login
```

## Security Considerations

1. **CORS Configuration**: The nginx config includes permissive CORS headers. Adjust them based on your security requirements.

2. **SSL Settings**: The configuration uses modern SSL settings. Older browsers might not be supported.

3. **Rate Limiting**: Consider adding rate limiting for API endpoints to prevent abuse.

## Final Verification

After deployment, verify:
- [ ] `https://deklarantlar.uz` loads correctly
- [ ] `https://api.deklarantlar.uz/auth/login` responds (even if with 401/400, no SSL errors)
- [ ] Login functionality works from the frontend
- [ ] No SSL certificate errors in browser console
- [ ] Backend logs show incoming requests

## Contact

If you encounter issues during deployment, check:
1. Nginx error logs
2. Backend application logs
3. Browser developer console
4. SSL certificate validity

The configuration should resolve the `net::ERR_CERT_COMMON_NAME_INVALID` error and make your API accessible via HTTPS.
