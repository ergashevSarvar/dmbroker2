#!/bin/bash

# API SSL Test Script for deklarantlar.uz
# This script tests the SSL configuration and API connectivity

echo "=========================================="
echo "API SSL Configuration Test"
echo "=========================================="

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Test 1: Check DNS resolution
echo -e "\n${YELLOW}1. Testing DNS resolution...${NC}"
if nslookup api.deklarantlar.uz > /dev/null 2>&1; then
    echo -e "${GREEN}✓ DNS resolution successful${NC}"
    echo "IP Address: $(nslookup api.deklarantlar.uz | grep 'Address:' | tail -1 | awk '{print $2}')"
else
    echo -e "${RED}✗ DNS resolution failed${NC}"
    echo "Please check your DNS configuration for api.deklarantlar.uz"
fi

# Test 2: Check SSL certificate
echo -e "\n${YELLOW}2. Testing SSL certificate...${NC}"
if timeout 10 openssl s_client -connect api.deklarantlar.uz:443 -servername api.deklarantlar.uz < /dev/null > /dev/null 2>&1; then
    echo -e "${GREEN}✓ SSL connection successful${NC}"
    
    # Get certificate details
    echo "Certificate details:"
    echo -n "Subject: "
    echo | openssl s_client -connect api.deklarantlar.uz:443 -servername api.deklarantlar.uz 2>/dev/null | openssl x509 -noout -subject | sed 's/subject=//'
    
    echo -n "Valid until: "
    echo | openssl s_client -connect api.deklarantlar.uz:443 -servername api.deklarantlar.uz 2>/dev/null | openssl x509 -noout -enddate | sed 's/notAfter=//'
    
    # Check SAN
    echo "Subject Alternative Names:"
    echo | openssl s_client -connect api.deklarantlar.uz:443 -servername api.deklarantlar.uz 2>/dev/null | openssl x509 -noout -text | grep -A 10 "Subject Alternative Name" | grep DNS
else
    echo -e "${RED}✗ SSL connection failed${NC}"
    echo "SSL certificate issue detected"
fi

# Test 3: Check HTTP to HTTPS redirect
echo -e "\n${YELLOW}3. Testing HTTP to HTTPS redirect...${NC}"
HTTP_RESPONSE=$(curl -s -I -w "%{http_code}" -o /dev/null http://api.deklarantlar.uz)
if [ "$HTTP_RESPONSE" = "301" ] || [ "$HTTP_RESPONSE" = "302" ]; then
    echo -e "${GREEN}✓ HTTP to HTTPS redirect working (${HTTP_RESPONSE})${NC}"
else
    echo -e "${RED}✗ HTTP to HTTPS redirect not working (${HTTP_RESPONSE})${NC}"
fi

# Test 4: Check HTTPS connectivity
echo -e "\n${YELLOW}4. Testing HTTPS connectivity...${NC}"
HTTPS_RESPONSE=$(curl -s -I -w "%{http_code}" -o /dev/null https://api.deklarantlar.uz)
if [ "$HTTPS_RESPONSE" = "200" ] || [ "$HTTPS_RESPONSE" = "404" ] || [ "$HTTPS_RESPONSE" = "405" ]; then
    echo -e "${GREEN}✓ HTTPS connection successful (${HTTPS_RESPONSE})${NC}"
else
    echo -e "${RED}✗ HTTPS connection failed (${HTTPS_RESPONSE})${NC}"
fi

# Test 5: Test specific API endpoint
echo -e "\n${YELLOW}5. Testing API login endpoint...${NC}"
LOGIN_RESPONSE=$(curl -s -w "%{http_code}" -o /dev/null -X POST https://api.deklarantlar.uz/auth/login \
    -H "Content-Type: application/json" \
    -d '{"username":"test","password":"test"}')

if [ "$LOGIN_RESPONSE" = "401" ] || [ "$LOGIN_RESPONSE" = "400" ] || [ "$LOGIN_RESPONSE" = "200" ]; then
    echo -e "${GREEN}✓ API endpoint accessible (${LOGIN_RESPONSE})${NC}"
    echo "Note: 401/400 is expected for invalid credentials"
else
    echo -e "${RED}✗ API endpoint not accessible (${LOGIN_RESPONSE})${NC}"
fi

# Test 6: Check backend connectivity (from server)
echo -e "\n${YELLOW}6. Testing backend connectivity (localhost:8080)...${NC}"
if command -v curl > /dev/null 2>&1; then
    BACKEND_RESPONSE=$(curl -s -w "%{http_code}" -o /dev/null http://localhost:8080/auth/login 2>/dev/null)
    if [ "$BACKEND_RESPONSE" = "405" ] || [ "$BACKEND_RESPONSE" = "401" ] || [ "$BACKEND_RESPONSE" = "400" ]; then
        echo -e "${GREEN}✓ Backend is running and accessible (${BACKEND_RESPONSE})${NC}"
    else
        echo -e "${RED}✗ Backend not accessible (${BACKEND_RESPONSE})${NC}"
        echo "Please check if your Spring Boot application is running on port 8080"
    fi
else
    echo -e "${YELLOW}⚠ curl not available, skipping backend test${NC}"
fi

# Test 7: Check nginx configuration
echo -e "\n${YELLOW}7. Testing nginx configuration...${NC}"
if command -v nginx > /dev/null 2>&1; then
    if nginx -t > /dev/null 2>&1; then
        echo -e "${GREEN}✓ Nginx configuration is valid${NC}"
    else
        echo -e "${RED}✗ Nginx configuration has errors${NC}"
        echo "Run 'sudo nginx -t' for details"
    fi
else
    echo -e "${YELLOW}⚠ nginx command not available${NC}"
fi

# Summary
echo -e "\n=========================================="
echo -e "${YELLOW}Test Summary${NC}"
echo "=========================================="
echo "If all tests pass, your API should be accessible via HTTPS."
echo "If any tests fail, check the deployment guide for troubleshooting steps."
echo ""
echo "Quick troubleshooting commands:"
echo "- Check nginx logs: sudo tail -f /var/log/nginx/error.log"
echo "- Check backend logs: sudo journalctl -u your-backend-service -f"
echo "- Test certificate: openssl s_client -connect api.deklarantlar.uz:443"
echo "- Reload nginx: sudo systemctl reload nginx"
echo ""
echo "For detailed instructions, see SSL-FIX-DEPLOYMENT-GUIDE.md"
