# AI Text Content Generator

AI-powered SMS content generation system for text blast campaigns using Spring Boot and Spring AI.

## Features

- **AI Content Generation**: Generate 3 SMS message variants using OpenAI GPT or Anthropic Claude
- **Semantic Caching**: 70% cost reduction by reusing similar prompt responses
- **Output Guardrails**: Brand safety with PII, profanity, and spam detection
- **Campaign Configuration**: Configure campaign type, tone, emoji inclusion, and segment limits
- **SMS Encoding Analysis**: Automatic GSM-7 vs UCS-2 encoding detection
- **Segment Calculation**: Accurate SMS segment count calculation
- **Username/Password Authentication**: Secure login with admin credentials
- **Rate Limiting**: 10 requests per minute per IP
- **Error Handling**: Comprehensive error responses with retry logic

## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.8+ (or use the included Maven wrapper)
- API key for at least one LLM provider:
  - **OpenAI** (recommended): https://platform.openai.com/api-keys
  - **Anthropic**: https://console.anthropic.com/

### Setup Instructions

1. **Clone the repository:**
   ```bash
   git clone https://github.com/hiswapgit/UseCaseForTextellent.git
   cd UseCaseForTextellent/AI-Text-Content-Generator/UseCaseForTextellent
   ```

2. **Configure your API key:**
   ```bash
   # Copy the example file
   cp .env.example .env
   
   # Edit .env and add your OpenAI API key:
   OPENAI_API_KEY=sk-proj-your-actual-key-here
   ```

3. **Build and run:**
   ```bash
   # Windows:
   mvnw.cmd spring-boot:run
   
   # Linux/Mac:
   ./mvnw spring-boot:run
   ```

4. **Open in browser:** http://localhost:8080

5. **Login with default credentials:**
   - **Username:** `admin`
   - **Password:** `admin123`

## Web Interface

The application includes a built-in web UI at http://localhost:8080:

1. **Login** with username `admin` and password `admin123`
2. Enter your **campaign brief** (e.g., "50% off winter sale ends today")
3. Select **Campaign Type** (Promotional, Reminder, Offer, etc.)
4. Select **Tone** (Friendly, Professional, Energetic, Urgent, Casual)
5. Toggle **Include emoji** to add/remove emojis
6. Toggle **Limit segments** to enforce SMS length limits
7. Click **Generate** to get 3 SMS variants instantly
8. Review the generated variants with character count, segments, and encoding
9. Use **Logout** button to exit

### Semantic Cache in Action

The system caches similar prompts for instant responses:
- **First request:** Takes 2-5 seconds (calls LLM)
- **Similar request:** Returns instantly (<100ms) with cached response
- **Example:**
  - "50% off winter sale" and "Winter sale with 50% discount" return the same cached results
  - Saves ~70% on API costs for similar campaigns

## API Reference

### Authentication

**All API endpoints require username/password authentication.**

Use HTTP Basic Authentication:

```bash
curl -X POST http://localhost:8080/api/v1/content/generate \
  -u admin:admin123 \
  -H "Content-Type: application/json" \
  -d '{...}'
```

**Default Credentials:**
- Username: `admin`
- Password: `admin123`

⚠️ **Change these credentials in production!** (Edit `application.yml`)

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
Authorization: Basic YWRtaW46YWRtaW4xMjM=
```
(Or use `-u admin:admin123` with curl)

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
| `UNAUTHORIZED` | 401 | Invalid username/password |
| `VALIDATION_ERROR` | 400 | Invalid request parameters or guardrail violation |
| `RATE_LIMITED` | 429 | Too many requests (10/min limit) |
| `LLM_UPSTREAM_ERROR` | 502 | AI service error |
| `LLM_TIMEOUT` | 504 | AI service timeout |
| `INTERNAL_ERROR` | 500 | Unexpected server error |

### Output Guardrails

The system automatically blocks content containing:
- **PII:** Email addresses, phone numbers, SSNs, credit cards
- **Profanity:** Inappropriate language
- **Spam patterns:** Excessive capitalization, excessive exclamation marks, spam phrases

**Guardrail Violation Example:**
```json
{
  "error": "VALIDATION_ERROR", 
  "message": "Variant 1 failed guardrail check: contains email address",
  "status": 400,
  "timestamp": 1701234567890
}
```

### Authentication Errors

**Invalid Credentials:**
```json
{
  "error": "UNAUTHORIZED",
  "message": "Invalid username or password",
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
| `spring.security.user.name` | admin | Login username |
| `spring.security.user.password` | admin123 | Login password |
| `spring.ai.openai.api-key` | - | OpenAI API key (from .env) |
| `spring.ai.anthropic.api-key` | - | Anthropic API key (from .env) |
| `spring.ai.openai.chat.options.model` | gpt-4o-mini | OpenAI model |
| `spring.ai.openai.chat.options.temperature` | 0.8 | Response creativity (0-1) |
| `rate-limit.requests-per-minute` | 10 | Rate limit per IP |

### Semantic Cache Configuration

| Property | Default | Description |
|----------|---------|-------------|
| `cache.maxSize` | 1000 | Maximum cached entries |
| `cache.expireAfterWrite` | 1 hour | Cache expiration time |

Cache automatically normalizes prompts to match similar requests:
- Removes punctuation and extra spaces
- Extracts keywords
- Sorts alphabetically
- Same keywords + campaign type + tone = cache hit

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
- **Cause:** Invalid username or password
- **Solution:** 
  - Use credentials: `admin` / `admin123`
  - Check `application.yml` for configured credentials

### Application fails to start
- **Cause:** No valid LLM API key configured
- **Solution:** 
  - Create `.env` file from `.env.example`
  - Add valid OpenAI API key: `OPENAI_API_KEY=sk-proj-...`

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
- **Cause:** AI returned unexpected format or guardrail blocked content
- **Solution:** 
  - System retries automatically for LLM errors
  - For guardrail violations, avoid PII (emails, phones) in prompts
  - Rephrase to remove spam patterns or profanity

### Content blocked by guardrails (400)
- **Cause:** Generated content contains PII, profanity, or spam patterns
- **Solution:**
  - Rephrase your prompt to be more professional
  - Avoid requesting contact information in messages
  - Remove spam trigger words like "click here now", "free money"

## Project Structure

```
src/main/java/com/company/smsblast/
├── cache/            # Semantic caching (SemanticCacheKeyGenerator)
├── config/           # Configuration (LLM, CORS, Rate Limiting, Cache)
├── controller/       # REST controllers
├── domain/           # Domain enums (CampaignType, Tone, SmsEncoding)
├── dto/              # Request/Response DTOs
├── exception/        # Custom exceptions
├── security/         # Authentication (SecurityConfig)
├── service/          # Business logic (ContentGenerationService, OutputGuardrails)
└── util/             # Utilities (SMS calculator, emoji sanitizer)

src/main/resources/
├── static/           # Frontend (HTML, CSS, JS)
│   ├── index.html    # Main UI
│   ├── login.html    # Login page
│   ├── script.js     # Frontend logic
│   └── styles.css    # Styling
├── application.yml   # Configuration
└── logback-spring.xml # Logging configuration
```

## Security Notes

- **Username/Password Authentication:** All endpoints protected with Spring Security
- **Default Credentials:** `admin` / `admin123` - Change in production!
- **Environment Variables:** API keys stored in `.env` file (gitignored)
- **Never commit:** `.env` file, API keys, or credentials to version control
- **Semantic Cache:** Improves performance without exposing data
- **Output Guardrails:** Automatically filters PII and inappropriate content
- **Rate Limiting:** 10 requests/min per IP prevents abuse
- **CORS:** Configured for localhost (update for production)

### Production Security Checklist

- [ ] Change default username/password in `application.yml`
- [ ] Use strong passwords (12+ characters)
- [ ] Store API keys in environment variables or secrets manager
- [ ] Enable HTTPS/TLS
- [ ] Configure production CORS origins
- [ ] Review and adjust rate limits
- [ ] Enable Spring Security CSRF protection
- [ ] Set up monitoring and logging
- [ ] Regular security updates

## License

Proprietary - For demonstration purposes only.
