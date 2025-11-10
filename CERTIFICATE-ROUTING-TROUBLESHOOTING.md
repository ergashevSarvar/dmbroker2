# Certificate Routing Troubleshooting Guide

This guide will help you diagnose and fix routing issues with the certificate verification functionality on your website.

## Problem Description

When users try to access URLs like `deklarantlar.uz/verify/AA202520001`, they encounter a "No routes matched location" error or see a blank page instead of the certificate verification page.

## Solution Steps

We've provided several tools and configurations to fix this issue. Follow these steps in order:

### 1. Server Configuration (NGINX)

The most common cause of the issue is incorrect NGINX configuration for handling React Router routes. 

1. **Update your NGINX configuration**:
   - Copy the contents of `nginx-certificate-config.conf` to your server's NGINX configuration.
   - Replace placeholder paths with your actual paths:
     - `/path/to/your/fullchain.pem` → Your SSL certificate path
     - `/path/to/your/frontend/build` → Your React app build directory
     - Update domain names if needed

2. **Test the configuration**:
   ```bash
   sudo nginx -t
   ```

3. **Apply the configuration**:
   ```bash
   sudo systemctl reload nginx
   ```

### 2. Frontend Routes Configuration

If your NGINX configuration is correct but you're still experiencing issues, check the React Router configuration:

1. **Ensure Certificate Routes are Prioritized**:
   - Import the `certificate-routes.jsx` file we created into your main router file.
   - Make sure these routes are defined OUTSIDE any layouts and BEFORE other routes.

2. **Verify Routes Structure**:
   - The certificate routes should NOT be nested inside other routes.
   - They should be rendered directly in the main router component.

### 3. Debug Using the Test Tools

We've created two debugging tools to help isolate the issue:

1. **Certificate Debugger Component**:
   - Access it at `/debug/certificate/AA202520001`
   - This will show detailed information about route parameters and API connections

2. **Standalone HTML Test Page**:
   - Use the `verify-certificate-test.html` file locally to test API connectivity
   - This helps determine if the issue is with the server, API, or frontend

### 4. Common Issues and Solutions

#### NGINX Issues:
- **Missing `try_files` directive**: Ensure the NGINX config includes `try_files $uri $uri/ /index.html;`
- **Location block ordering**: More specific location blocks should be defined before more general ones
- **Cache issues**: Users may need to clear their browser cache

#### Frontend Issues:
- **React Router version mismatch**: Ensure you're using compatible versions of React Router
- **Component imports**: Check that all components are correctly imported and exported
- **Route parameters**: Verify that the `:certificateNumber` parameter is being extracted correctly

#### API Issues:
- **CORS configuration**: Ensure your API allows requests from your frontend domain
- **API URL construction**: Check how API URLs are constructed in your components

### 5. Monitoring and Testing

Once you've applied the fixes:

1. **Test multiple certificate numbers**: Try different certificate values
2. **Test on different browsers**: Ensure compatibility across Chrome, Firefox, Safari, etc.
3. **Monitor server logs**: Check NGINX error logs for any issues

## Additional Resources

- The `CertificateDebugger.jsx` component: A debugging tool for certificate routing issues
- The `certificate-routes.jsx` file: A dedicated routing configuration for certificate-related routes
- The `verify-certificate-test.html` file: A standalone test page for checking API connectivity

## Support

If you continue to experience issues after following these steps, please collect the following information:

1. NGINX error logs
2. Console output from the browser when accessing the certificate URL
3. Network tab requests in the browser's developer tools
4. Screenshots of any error messages

This information will help diagnose any persistent issues. 