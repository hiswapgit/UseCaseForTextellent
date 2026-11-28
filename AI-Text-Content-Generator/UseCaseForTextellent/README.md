# AI Text Content Generator

AI-powered SMS content generation system for text blast campaigns using Spring Boot and Spring AI.

## Features

- **AI Content Generation**: Generate 3 SMS message variants using OpenAI GPT or Anthropic Claude
- **Campaign Configuration**: Configure campaign type, tone, emoji inclusion, and segment limits
- **SMS Encoding Analysis**: Automatic GSM-7 vs UCS-2 encoding detection
- **Segment Calculation**: Accurate SMS segment count calculation
- **Auto Provider Detection**: Automatically uses whichever LLM provider has a valid API key
- **Rate Limiting**: 10 requests per minute per IP
- **Error Handling**: Comprehensive error responses with retry logic

## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.8+ (or use the included Maven wrapper)
- API key for at least one LLM provider:
  - **OpenAI** (recommended): https://platform.openai.com/api-keys
  - **Anthropic**: https://console.anthropic.com/

### Running the Application

1. **Configure your API keys** in `.env` file or environment variables:
   ```bash
   # Copy the example file
   cp .env.example .env
   
   # Edit .env and add your keys:
   # - OPENAI_API_KEY=your-openai-key
   # - API_KEY=your-secret-api-key (for endpoint security)
   ```

2. **Generate a secure API key** (optional, for production):
   ```bash
   # Generate random API key (PowerShell)
   -join ((48..57) + (65..90) + (97..122) | Get-Random -Count 32 | % {[char]$_})
   
   # Or use OpenSSL (Git Bash)
   openssl rand -hex 32
   ```

3. **Build and run:**
   ```bash
   ./mvnw clean compile
   ./mvnw spring-boot:run
   ```

3. **Open in browser:** http://localhost:8080

### Using Environment Variables (Recommended for Production)

Instead of hardcoding keys, use environment variables:

```bash
export OPENAI_API_KEY=sk-proj-your-key-here
./mvnw spring-boot:run
```

Then update `application.yml`:
```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
```

## Web Interface

The application includes a built-in web UI at http://localhost:8080:

1. Click **"AI Content Generator"** button
2. Select **Campaign Type** (Promotional, Reminder, Offer, etc.)
3. Select **Tone** (Friendly, Professional, Energetic)
4. Toggle **Limit segments** and **Include emoji** as needed
5. Enter your campaign brief
6. Click **Generate** to get 3 SMS variants
7. Click **Select** on your preferred variant to use it

## API Reference

### Authentication

**All API endpoints require authentication via API Key.**

Include the API key in the `X-API-Key` header:

```bash
curl -X POST http://localhost:8080/api/v1/content/generate \
  -H "Content-Type: application/json" \
  -H "X-API-Key: your-secret-api-key" \
  -d '{...}'
```

**Default Development API Key:** `dev-api-key-change-in-production-12345`  
⚠️ **Change this in production!**

### Generate Content

**Endpoint:** `POST /api/v1/content/generate`

**Request Body:**
```json
{
  "campaignType": "PROMOTIONAL",
  "tone": "FRIENDLY",
  "limitSegments": true,
  "includeEmoji": true,
  "prompt": "Promote our summer sale with 20% discount on all items"
}
```

**Headers:**
```
Content-Type: application/json
X-API-Key: your-secret-api-key
```

**Campaign Types:** `PROMOTIONAL`, `REMINDER`, `OFFER`, `ANNOUNCEMENT`, `EVENT`, `RE_ENGAGEMENT`, `OTHER`

**Tones:** `FRIENDLY`, `PROFESSIONAL`, `ENERGETIC`

**Response (200 OK):**
```json
{
  "requestId": "550e8400-e29b-41d4-a716-446655440000",
  "limitApplied": true,
  "variants": [
    {
      "id": 1,
      "text": "🎉 Summer Sale! Get 20% off everything this weekend only! Shop now: example.com",
      "characterCount": 78,
      "segments": 1,
      "encoding": "UCS2"
    },
    {
      "id": 2,
      "text": "Summer savings are here! Enjoy 20% off all items. Limited time offer - shop today!",
      "characterCount": 82,
      "segments": 1,
      "encoding": "GSM7"
    },
    {
      "id": 3,
      "text": "Don't miss out! 20% discount on everything this summer. Visit us now!",
      "characterCount": 69,
      "segments": 1,
      "encoding": "GSM7"
    }
  ],
  "warnings": []
}
```

## Error Codes

| Code | HTTP Status | Description |
|------|-------------|-------------|
| `UNAUTHORIZED` | 401 | Missing or invalid API key |
| `VALIDATION_ERROR` | 400 | Invalid request parameters |
| `RATE_LIMITED` | 429 | Too many requests (10/min limit) |
| `LLM_UPSTREAM_ERROR` | 502 | AI service error |
| `LLM_TIMEOUT` | 504 | AI service timeout |
| `INTERNAL_ERROR` | 500 | Unexpected server error |

### Authentication Errors

**Missing API Key:**
```json
{
  "error": "UNAUTHORIZED",
  "message": "Missing API key. Include 'X-API-Key' header.",
  "status": 401,
  "timestamp": 1701234567890
}
```

**Invalid API Key:**
```json
{
  "error": "UNAUTHORIZED",
  "message": "Invalid API key.",
  "status": 401,
  "timestamp": 1701234567890
}
```

## SMS Segment Calculation

### GSM-7 Encoding (Standard Characters)
- Single message: 160 characters
- Concatenated: 153 characters per segment
- Extension characters (`€`, `^`, `{`, `}`, `[`, `]`, `~`, `|`, `\`) count as 2

### UCS-2/Unicode Encoding (Emoji & Special Characters)
- Single message: 70 characters
- Concatenated: 67 characters per segment
- Emoji and special Unicode characters force UCS-2

### Segment Limits
- **When enabled:** Maximum 9 segments (1377 GSM-7 or 603 UCS-2 characters)
- **When disabled:** Maximum 5000 characters (safety ceiling)

## Configuration

### application.yml Settings

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | 8080 | Server port |
| `api.key.value` | - | API key for authentication |
| `api.key.enabled` | true | Enable/disable API key auth |
| `api.key.header-name` | X-API-Key | Header name for API key |
| `spring.ai.openai.api-key` | - | OpenAI API key |
| `spring.ai.anthropic.api-key` | - | Anthropic API key |
| `spring.ai.openai.chat.options.model` | gpt-4o-mini | OpenAI model |
| `spring.ai.openai.chat.options.temperature` | 0.8 | Response creativity (0-1) |
| `rate-limit.requests-per-minute` | 10 | Rate limit per IP |
| `cors.allowed-origin` | http://localhost:5173 | Allowed CORS origin |

### LLM Provider Priority

The application automatically detects which provider to use based on valid API keys:
1. **OpenAI** (if `OPENAI_API_KEY` is set and valid)
2. **Anthropic** (if `ANTHROPIC_API_KEY` is set and valid)

## Actuator Endpoints

- **Health:** `GET /actuator/health`
- **Info:** `GET /actuator/info`
- **Metrics:** `GET /actuator/metrics`

## Demo Prompts

Try these example prompts to test the generator:

1. **Promotional Campaign:**
   > "Announce our weekend flash sale with 30% off on electronics. Create urgency."

2. **Appointment Reminder:**
   > "Remind customers about their upcoming dental appointment tomorrow at 2 PM."

3. **Re-engagement:**
   > "Win back inactive customers with a special 'we miss you' offer."

4. **Event Announcement:**
   > "Invite customers to our grand opening event this Saturday with free refreshments."

5. **Offer Campaign:**
   > "Promote buy-one-get-one-free deal on coffee drinks this week only."

## Troubleshooting

### Unauthorized Error (401)
- **Cause:** Missing or invalid API key
- **Solution:** 
  - Check that you're including the `X-API-Key` header
  - Verify your API key matches the configured value
  - Default development key: `dev-api-key-change-in-production-12345`

### Application fails to start
- **Cause:** No valid LLM API key configured
- **Solution:** Add a valid OpenAI or Anthropic API key to `application.yml`

### "No credits remaining" error
- **Cause:** OpenAI account has no API credits
- **Solution:** Add credits at https://platform.openai.com/settings/organization/billing/

### Rate limit exceeded (429)
- **Cause:** More than 10 requests per minute from same IP
- **Solution:** Wait for the Retry-After period specified in response header

### LLM timeout (504)
- **Cause:** AI service took longer than 20 seconds
- **Solution:** Try again with a shorter/clearer prompt

### Invalid response (502)
- **Cause:** AI returned unexpected format
- **Solution:** System retries automatically; try again with clearer prompt

## Project Structure

```
src/main/java/com/company/smsblast/
├── config/           # Configuration (LLM, CORS, Rate Limiting)
├── controller/       # REST controllers
├── domain/           # Domain enums (CampaignType, Tone, SmsEncoding)
├── dto/              # Request/Response DTOs
├── exception/        # Custom exceptions
├── service/          # Business logic
└── util/             # Utilities (SMS calculator, emoji sanitizer)

src/main/resources/
├── static/           # Frontend (HTML, CSS, JS)
├── application.yml   # Configuration
└── logback-spring.xml # Logging configuration
```

## Security Notes

- **API Key Authentication:** All API endpoints require a valid API key
- **Change Default Key:** The development API key must be changed in production
- **Environment Variables:** Store API keys in environment variables, never in code
- API keys should be stored in environment variables for production
- Keys are never logged or exposed in API responses
- CORS is restricted to configured frontend origin
- Rate limiting protects against abuse (10 requests/min per IP)
- Prompt injection protection built into LLM prompts
- Constant-time comparison prevents timing attacks on API key validation

### Generating Secure API Keys

```powershell
# PowerShell
-join ((48..57) + (65..90) + (97..122) | Get-Random -Count 32 | % {[char]$_})

# Or Git Bash / Linux
openssl rand -hex 32

# Or use online generator: https://www.uuidgenerator.net/api/guid
```

## License

Proprietary - For demonstration purposes only.
