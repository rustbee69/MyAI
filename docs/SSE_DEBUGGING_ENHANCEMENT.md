# SSE Response Body Debugging Enhancement

## Summary
Enhanced the SSE client (`OkHttpSSEClient.kt`) with comprehensive logging for debugging SSE response bodies and request details.

## Changes Made

### 1. Enhanced SSE Response Body Logging
- Added `Log.i()` calls in `onMessage()` to print raw SSE response chunks to Android console
- Each SSE chunk is now logged with clear delimiters for easy identification
- Format: `=== SSE RAW RESPONSE BODY ===` followed by the actual data

### 2. Enhanced JSON Response Body Logging  
- Added `Log.i()` calls in `handleJsonResponse()` to print full JSON response bodies
- Non-streaming responses are now clearly logged to console
- Format: `=== JSON RAW RESPONSE BODY ===` followed by the actual JSON

### 3. Enhanced Request Logging
- Added comprehensive HTTP request logging including URL, method, headers, and body
- Request details are logged before sending for better traceability
- Format: `=== HTTP REQUEST DETAILS ===` with full request information

### 4. Enhanced Parsed Response Logging
- Added detailed logging of parsed SSE responses showing:
  - Response ID
  - Model used
  - Thinking mode status
  - Content deltas
- Format: `=== SSE PARSED RESPONSE ===` with structured data

### 5. Enhanced Message API Request Logging
- Added logging of message API request parameters including:
  - Conversation ID
  - Message content
  - Stream output setting
  - Fast model setting
- Format: `=== MESSAGE API REQUEST START ===` with all parameters

## How to Use

### Viewing Logs
1. **Android Studio Logcat**: Filter by tag `OkHttpSSEClient` to see all debug output
2. **File Logging**: SSE data is also written to `/sdcard/Download/sse_eventsource_debug.log`

### Log Levels
- `Log.i()`: Important information like raw response bodies and request details
- `Log.d()`: Debug information like parsed responses and performance metrics
- `Log.e()`: Error information

### Filtering Examples
```bash
# In Android Studio Logcat, use these filters:
tag:OkHttpSSEClient level:info     # For raw response bodies and requests
tag:OkHttpSSEClient level:debug    # For parsed responses and detailed flow
tag:OkHttpSSEClient level:error    # For errors only
```

## Benefits
1. **Complete visibility** into SSE communication flow
2. **Raw response data** available for debugging parsing issues
3. **Request/response correlation** with clear logging boundaries
4. **Performance tracking** with timing information
5. **Error traceability** with comprehensive error logging

## Testing
The enhanced logging will be active during:
- Voice call flows using ASR → Message API → TTS
- Manual message sending in chat interface
- Any SSE or JSON API communication

All existing functionality remains unchanged - only logging was enhanced.
