const GSM7_BASIC = "@£$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà";
const GSM7_EXT = "^{}\\[~]|€";

function analyzeSegments(text) {
  if (!text) return { encoding: 'GSM-7', length: 0, segments: 0 };
  let isGsm7 = true;
  let units = 0;
  for (let char of text) {
    if (GSM7_BASIC.includes(char)) units += 1;
    else if (GSM7_EXT.includes(char)) units += 2;
    else { isGsm7 = false; break; }
  }
  if (!isGsm7) {
    units = [...text].length;
    const segments = units === 0 ? 0 : units <= 70 ? 1 : Math.ceil(units / 67);
    return { encoding: 'UCS-2', length: units, segments };
  }
  const segments = units === 0 ? 0 : units <= 160 ? 1 : Math.ceil(units / 153);
  return { encoding: 'GSM-7', length: units, segments };
}
const messageText = document.getElementById('messageText');
const counter = document.getElementById('counter');
const submitBtn = document.getElementById('submitBtn');
const aiGeneratorBtn = document.getElementById('aiGeneratorBtn');
const modal = document.getElementById('aiModal');
const closeBtn = document.querySelector('.close');
const generateBtn = document.getElementById('generateBtn');
const resultsPanel = document.getElementById('results');
const toast = document.getElementById('toast');

messageText.addEventListener('input', () => {
  const result = analyzeSegments(messageText.value);
  counter.textContent = `${result.length} chars · ${result.segments} segments · ${result.encoding}`;
  submitBtn.disabled = !messageText.value.trim();
});
submitBtn.addEventListener('click', () => {
  showToast('The campaign has been submitted.');
  messageText.value = '';
  messageText.dispatchEvent(new Event('input'));
});
aiGeneratorBtn.addEventListener('click', () => modal.style.display = 'block');
closeBtn.addEventListener('click', () => modal.style.display = 'none');
window.addEventListener('click', (e) => { if (e.target === modal) modal.style.display = 'none'; });

// Cost warning toggle
const limitSegmentsCheckbox = document.getElementById('limitSegments');
const costWarning = document.getElementById('costWarning');
limitSegmentsCheckbox.addEventListener('change', (e) => {
  costWarning.style.display = e.target.checked ? 'none' : 'block';
});
generateBtn.addEventListener('click', async () => {
  const req = {
    campaignType: document.getElementById('campaignType').value,
    tone: document.getElementById('tone').value,
    limitSegments: document.getElementById('limitSegments').checked,
    includeEmoji: document.getElementById('includeEmoji').checked,
    prompt: document.getElementById('prompt').value
  };
  if (!req.prompt || req.prompt.length < 5) { showToast('Prompt must be at least 5 characters'); return; }
  generateBtn.disabled = true;
  generateBtn.textContent = 'Generating...';
  resultsPanel.innerHTML = '<div class="loading-spinner"></div>';
  try {
    const res = await fetch('/api/v1/content/generate', {
      method: 'POST',
      headers: { 
        'Content-Type': 'application/json'
      },
      body: JSON.stringify(req)
    });
    const data = await res.json();
    if (!res.ok) {
      // Handle specific error codes
      const errorCode = data.code || 'UNKNOWN';
      let errorMessage = data.message || 'Generation failed';
      
      if (errorCode === 'VALIDATION_ERROR') {
        errorMessage = 'Validation error: ' + errorMessage;
      } else if (errorCode === 'LLM_TIMEOUT') {
        errorMessage = 'Request timed out. Please try again.';
      } else if (errorCode === 'LLM_UPSTREAM_ERROR') {
        errorMessage = 'AI service error. Please try again.';
      } else if (errorCode === 'RATE_LIMITED') {
        const retryAfter = res.headers.get('Retry-After') || '60';
        errorMessage = 'Too many requests. Please wait ' + retryAfter + ' seconds.';
      }
      
      displayError(errorMessage, errorCode !== 'VALIDATION_ERROR');
      return;
    }
    displayVariants(data.variants);
  } catch (err) {
    if (err.name === 'TypeError' && err.message.includes('fetch')) {
      displayError('Network error. Please check your connection.', true);
    } else {
      displayError('Error: ' + err.message, true);
    }
  } finally {
    generateBtn.disabled = false;
    generateBtn.textContent = 'Generate';
  }
});

function displayError(message, showRetry) {
  resultsPanel.innerHTML = `
    <div class="error-panel">
      <p class="error-message">⚠️ ${message}</p>
      ${showRetry ? '<button id="retryBtn" class="btn-retry">Retry</button>' : ''}
    </div>
  `;
  if (showRetry) {
    document.getElementById('retryBtn').addEventListener('click', () => {
      generateBtn.click();
    });
  }
}
function displayVariants(variants) {
  resultsPanel.innerHTML = '<h3>Generated Variants (click to use):</h3>';
  variants.forEach((v, i) => {
    const card = document.createElement('div');
    card.className = 'variant-card';
    card.innerHTML = `<strong>Variant ${i + 1}</strong><p>${v.text}</p><small>${v.characterCount} chars · ${v.segments} segments · ${v.encoding}</small>`;
    card.addEventListener('click', () => {
      messageText.value = v.text;
      messageText.dispatchEvent(new Event('input'));
      modal.style.display = 'none';
      showToast('Variant selected!');
    });
    resultsPanel.appendChild(card);
  });
}
function showToast(msg) {
  toast.textContent = msg;
  toast.style.display = 'block';
  setTimeout(() => toast.style.display = 'none', 3000);
}