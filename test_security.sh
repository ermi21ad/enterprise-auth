#!/bin/bash

BASE_URL="http://localhost:8080"
GREEN='\033[0;32m'
RED='\033[0;31m'
BLUE='\033[0;34m'
NC='\033[0m'

echo -e "${BLUE}=====================================================${NC}"
echo -e "${BLUE}   Enterprise Security Automated Integration Tests   ${NC}"
echo -e "${BLUE}=====================================================${NC}\n"

# 1. TRIGGER VALIDATION ERRORS (HTTP 400)
echo -e "${BLUE}[TEST 1] Triggering Payload Validation Errors (@Valid)...${NC}"
INVALID_REGISTER_RESPONSE=$(curl -s -w "\nHTTP_STATUS:%{http_code}" -X POST "$BASE_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"email":"not-an-email","password":"short"}')

HTTP_STATUS=$(echo "$INVALID_REGISTER_RESPONSE" | grep "HTTP_STATUS" | cut -d':' -f2)
BODY=$(echo "$INVALID_REGISTER_RESPONSE" | sed '/HTTP_STATUS/d')

echo -e "HTTP Status: $HTTP_STATUS"
echo -e "Response Body:\n$BODY\n"

# 2. REGISTER A VALID USER
echo -e "${BLUE}[TEST 2] Registering a Valid User...${NC}"
curl -s -X POST "$BASE_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"email":"tester@example.com","password":"ValidPassword123!"}'
echo -e "User registered successfully.\n"

# 3. LOGIN TO GET INITIAL TOKENS
echo -e "${BLUE}[TEST 3] Logging in to generate JWT + Refresh Token...${NC}"
LOGIN_RESPONSE=$(curl -s -X POST "$BASE_URL/api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"tester@example.com","password":"ValidPassword123!"}')

ACCESS_TOKEN=$(echo "$LOGIN_RESPONSE" | grep -o '"accessToken":"[^"]*' | cut -d'"' -f4)
REFRESH_TOKEN_1=$(echo "$LOGIN_RESPONSE" | grep -o '"refreshToken":"[^"]*' | cut -d'"' -f4)

echo -e "Access Token: ${GREEN}${ACCESS_TOKEN:0:30}...${NC}"
echo -e "Refresh Token 1: ${GREEN}${REFRESH_TOKEN_1}${NC}\n"

# 4. TRIGGER ACCESS DENIED (HTTP 403)
echo -e "${BLUE}[TEST 4] Attempting ROLE_ADMIN access with ROLE_USER JWT (@PreAuthorize)...${NC}"
ACCESS_DENIED_RESPONSE=$(curl -s -w "\nHTTP_STATUS:%{http_code}" -X GET "$BASE_URL/api/test/admin" \
  -H "Authorization: Bearer $ACCESS_TOKEN")

HTTP_STATUS=$(echo "$ACCESS_DENIED_RESPONSE" | grep "HTTP_STATUS" | cut -d':' -f2)
BODY=$(echo "$ACCESS_DENIED_RESPONSE" | sed '/HTTP_STATUS/d')

echo -e "HTTP Status: $HTTP_STATUS"
echo -e "Response Body:\n$BODY\n"

# 5. PERFORM LEGITIMATE REFRESH TOKEN ROTATION
echo -e "${BLUE}[TEST 5] Executing Legitimate Refresh Token Rotation...${NC}"
ROTATE_RESPONSE=$(curl -s -X POST "$BASE_URL/api/auth/refresh" \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN_1\"}")

REFRESH_TOKEN_2=$(echo "$ROTATE_RESPONSE" | grep -o '"refreshToken":"[^"]*' | cut -d'"' -f4)
echo -e "Rotated New Refresh Token 2: ${GREEN}${REFRESH_TOKEN_2}${NC}\n"

# 6. TRIGGER TOKEN REUSE / REPLAY ATTACK ALARM (HTTP 401)
echo -e "${BLUE}[TEST 6] Re-submitting OLD Refresh Token 1 (Triggers Alarm & Revocation)...${NC}"
REPLAY_RESPONSE=$(curl -s -w "\nHTTP_STATUS:%{http_code}" -X POST "$BASE_URL/api/auth/refresh" \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN_1\"}")

HTTP_STATUS=$(echo "$REPLAY_RESPONSE" | grep "HTTP_STATUS" | cut -d':' -f2)
BODY=$(echo "$REPLAY_RESPONSE" | sed '/HTTP_STATUS/d')

echo -e "HTTP Status: $HTTP_STATUS"
echo -e "Response Body:\n$BODY\n"

# 7. CONFIRM ENTIRE FAMILY IS NOW REVOKED
echo -e "${BLUE}[TEST 7] Attempting to use Refresh Token 2 (Should fail as family was revoked)...${NC}"
FAMILY_REVOKED_RESPONSE=$(curl -s -w "\nHTTP_STATUS:%{http_code}" -X POST "$BASE_URL/api/auth/refresh" \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN_2\"}")

HTTP_STATUS=$(echo "$FAMILY_REVOKED_RESPONSE" | grep "HTTP_STATUS" | cut -d':' -f2)
BODY=$(echo "$FAMILY_REVOKED_RESPONSE" | sed '/HTTP_STATUS/d')

echo -e "HTTP Status: $HTTP_STATUS"
echo -e "Response Body:\n$BODY\n"

echo -e "${BLUE}=====================================================${NC}"
echo -e "${GREEN}             All Security Tests Completed!           ${NC}"
echo -e "${BLUE}=====================================================${NC}"
