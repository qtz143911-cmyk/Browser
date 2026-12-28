package com.example.browser

import com.example.data.ai.ActionType
import com.example.data.ai.DomElement
import com.example.data.ai.DomSnapshot
import com.example.data.ai.PlannedAction
import org.json.JSONObject
import java.net.URI

data class DomActionResult(
    val ok: Boolean,
    val message: String,
    val extractedText: String = ""
)

object DomInspector {

    fun extractDomain(url: String): String {
        return try {
            URI(url).host?.lowercase()?.removePrefix("www.") ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun isLocalSandbox(url: String): Boolean {
        return extractDomain(url) == "lab.pilottab.internal"
    }

    fun buildExtractDomScript(
        blockSensitiveFields: Boolean,
        redactPii: Boolean
    ): String {
        val blockFlag = if (blockSensitiveFields) "true" else "false"
        val piiFlag = if (redactPii) "true" else "false"
        return """
            (function() {
              try {
                const blockSensitive = $blockFlag;
                const redactPii = $piiFlag;
                const sensitiveRegex = /password|passwd|secret|token|apikey|api_key|cardnumber|card-number|cc-|cvv|cvc|ssn|social.?security|bank|routing/i;
                const emailRegex = /[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/g;
                const phoneRegex = /(\+?\d{1,2}[\s.-]?)?\(?\d{3}\)?[\s.-]\d{3}[\s.-]\d{4}/g;

                function cleanText(raw, maxLen) {
                  let t = (raw || '').replace(/\s+/g, ' ').trim();
                  if (redactPii) {
                    t = t.replace(emailRegex, '[EMAIL_REDACTED]').replace(phoneRegex, '[PHONE_REDACTED]');
                  }
                  return t.length > maxLen ? t.slice(0, maxLen) + '...' : t;
                }

                function cssEscapeId(id) {
                  return '#' + id.replace(/([!"#$%&'()*+,.\/:;<=>?@\[\\\]^`{|}~])/g, '\\$1');
                }

                function buildSelector(el) {
                  if (el.id) return cssEscapeId(el.id);
                  if (el.name) {
                    const tag = el.tagName.toLowerCase();
                    const q = tag + '[name="' + String(el.name).replace(/"/g, '\\"') + '"]';
                    try {
                      if (document.querySelectorAll(q).length === 1) return q;
                    } catch (_) {}
                  }
                  const parts = [];
                  let cur = el;
                  while (cur && cur.nodeType === 1 && parts.length < 5) {
                    let seg = cur.tagName.toLowerCase();
                    if (cur.id) {
                      parts.unshift(cssEscapeId(cur.id));
                      break;
                    }
                    let idx = 1;
                    let sib = cur.previousElementSibling;
                    while (sib) {
                      if (sib.tagName === cur.tagName) idx++;
                      sib = sib.previousElementSibling;
                    }
                    seg += ':nth-of-type(' + idx + ')';
                    parts.unshift(seg);
                    cur = cur.parentElement;
                  }
                  return parts.join(' > ');
                }

                function getLabel(el) {
                  if (el.id) {
                    const lbl = document.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
                    if (lbl && lbl.innerText) return cleanText(lbl.innerText, 80);
                  }
                  const parentLabel = el.closest('label');
                  if (parentLabel && parentLabel.innerText) return cleanText(parentLabel.innerText, 80);
                  const aria = el.getAttribute('aria-label');
                  if (aria) return cleanText(aria, 80);
                  if (el.innerText && ['BUTTON', 'A'].includes(el.tagName)) return cleanText(el.innerText, 80);
                  if (el.placeholder) return cleanText(el.placeholder, 80);
                  if (el.title) return cleanText(el.title, 80);
                  if (el.name) return cleanText(el.name, 60);
                  return cleanText(el.tagName.toLowerCase(), 40);
                }

                function isVisible(el) {
                  const style = window.getComputedStyle(el);
                  if (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0') return false;
                  const rect = el.getBoundingClientRect();
                  return rect.width > 0 && rect.height > 0;
                }

                let redactedCount = 0;
                const elements = [];
                const nodes = document.querySelectorAll('a[href], button, input, select, textarea, [role="button"], [role="checkbox"], [role="radio"]');

                for (let i = 0; i < nodes.length && elements.length < 70; i++) {
                  const el = nodes[i];
                  if (!isVisible(el)) continue;
                  const tag = el.tagName.toLowerCase();
                  const type = (el.getAttribute('type') || (tag === 'button' ? 'button' : tag)).toLowerCase();
                  if (type === 'hidden') continue;

                  const descriptor = [el.id, el.name, el.getAttribute('autocomplete'), el.placeholder, el.getAttribute('aria-label')].join(' ');
                  const isSensitive = type === 'password' || (blockSensitive && sensitiveRegex.test(descriptor));
                  if (isSensitive) {
                    redactedCount++;
                    elements.push({
                      index: elements.length,
                      tag: tag,
                      type: type,
                      selector: '[REDACTED]',
                      label: getLabel(el) || 'Protected Field',
                      value: '[REDACTED]',
                      placeholder: '',
                      checked: false,
                      options: [],
                      sensitiveBlocked: true
                    });
                    continue;
                  }

                  const options = tag === 'select'
                    ? Array.from(el.options || []).slice(0, 20).map(o => cleanText(o.text || o.value, 60))
                    : [];

                  let value = '';
                  if (tag === 'input' || tag === 'textarea' || tag === 'select') {
                    value = cleanText(String(el.value || ''), 80);
                  }

                  elements.push({
                    index: elements.length,
                    tag: tag,
                    type: type,
                    selector: buildSelector(el),
                    label: getLabel(el),
                    value: value,
                    placeholder: cleanText(el.placeholder || '', 60),
                    checked: Boolean(el.checked),
                    options: options,
                    sensitiveBlocked: false
                  });
                }

                const headings = Array.from(document.querySelectorAll('h1, h2, h3, legend, .question-title'))
                  .slice(0, 25)
                  .map(h => cleanText(h.innerText, 120))
                  .filter(Boolean);

                const bodyText = cleanText(document.body ? document.body.innerText : '', 4500);

                return JSON.stringify({
                  title: cleanText(document.title || 'Untitled Page', 120),
                  url: window.location.href,
                  headings: headings,
                  visibleText: bodyText,
                  elements: elements,
                  redactedCount: redactedCount,
                  piiRedacted: redactPii
                });
              } catch (err) {
                return JSON.stringify({ error: String(err) });
              }
            })();
        """.trimIndent()
    }

    fun parseDomSnapshot(rawEvalResult: String): DomSnapshot? {
        val unwrapped = unquoteWebViewResult(rawEvalResult) ?: return null
        return try {
            val json = JSONObject(unwrapped)
            if (json.has("error")) return null
            val url = json.optString("url", "")
            val headingsArr = json.optJSONArray("headings")
            val headings = buildList {
                if (headingsArr != null) {
                    for (i in 0 until headingsArr.length()) {
                        add(headingsArr.optString(i))
                    }
                }
            }
            val elementsArr = json.optJSONArray("elements")
            val elements = buildList {
                if (elementsArr != null) {
                    for (i in 0 until elementsArr.length()) {
                        val obj = elementsArr.getJSONObject(i)
                        val optArr = obj.optJSONArray("options")
                        val options = buildList {
                            if (optArr != null) {
                                for (j in 0 until optArr.length()) {
                                    add(optArr.optString(j))
                                }
                            }
                        }
                        add(
                            DomElement(
                                index = obj.optInt("index", i),
                                tag = obj.optString("tag", ""),
                                type = obj.optString("type", ""),
                                selector = obj.optString("selector", ""),
                                label = obj.optString("label", ""),
                                value = obj.optString("value", ""),
                                placeholder = obj.optString("placeholder", ""),
                                checked = obj.optBoolean("checked", false),
                                options = options,
                                sensitiveBlocked = obj.optBoolean("sensitiveBlocked", false)
                            )
                        )
                    }
                }
            }
            DomSnapshot(
                title = json.optString("title", "Untitled"),
                url = url,
                domain = extractDomain(url),
                headings = headings,
                visibleText = json.optString("visibleText", ""),
                elements = elements,
                redactedCount = json.optInt("redactedCount", 0),
                piiRedacted = json.optBoolean("piiRedacted", true)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun buildExecuteActionScript(
        action: PlannedAction,
        highlightElement: Boolean,
        blockSensitiveFields: Boolean
    ): String {
        val typeJson = JSONObject.quote(action.type.wireName)
        val selectorJson = JSONObject.quote(action.selector)
        val valueJson = JSONObject.quote(action.value)
        val highlightFlag = if (highlightElement) "true" else "false"
        val blockFlag = if (blockSensitiveFields) "true" else "false"

        return """
            (function() {
              try {
                const actionType = $typeJson;
                const selector = $selectorJson;
                const val = $valueJson;
                const highlight = $highlightFlag;
                const blockSensitive = $blockFlag;
                const sensitiveRegex = /password|passwd|secret|token|apikey|cardnumber|cc-|cvv|cvc|ssn/i;

                if (actionType === 'SCROLL_DOWN') {
                  window.scrollBy({ top: Math.round(window.innerHeight * 0.72), behavior: 'smooth' });
                  return JSON.stringify({ ok: true, message: 'Scrolled page down.' });
                }
                if (actionType === 'SCROLL_UP') {
                  window.scrollBy({ top: -Math.round(window.innerHeight * 0.72), behavior: 'smooth' });
                  return JSON.stringify({ ok: true, message: 'Scrolled page up.' });
                }
                if (actionType === 'WAIT') {
                  return JSON.stringify({ ok: true, message: 'Paused briefly for page stability.' });
                }

                if (!selector || selector === '[REDACTED]') {
                  return JSON.stringify({ ok: false, message: 'Blocked: protected or empty selector.' });
                }

                const el = document.querySelector(selector);
                if (!el) {
                  return JSON.stringify({ ok: false, message: 'Element not found for selector: ' + selector });
                }

                const typeAttr = (el.getAttribute('type') || '').toLowerCase();
                const descriptor = [el.id, el.name, el.getAttribute('autocomplete'), el.placeholder, el.getAttribute('aria-label')].join(' ');
                if (typeAttr === 'password' || (blockSensitive && sensitiveRegex.test(descriptor) && actionType === 'TYPE')) {
                  return JSON.stringify({ ok: false, message: 'Security Shield blocked interaction with sensitive field.' });
                }

                el.scrollIntoView({ behavior: 'smooth', block: 'center' });

                if (highlight) {
                  const prevOutline = el.style.outline;
                  const prevOffset = el.style.outlineOffset;
                  el.style.outline = '3px solid #10B981';
                  el.style.outlineOffset = '3px';
                  setTimeout(() => {
                    el.style.outline = prevOutline;
                    el.style.outlineOffset = prevOffset;
                  }, 1400);
                }

                if (actionType === 'EXTRACT_TEXT') {
                  const text = (el.innerText || el.value || '').replace(/\s+/g, ' ').trim().slice(0, 600);
                  return JSON.stringify({ ok: true, message: 'Extracted text.', extractedText: text });
                }

                if (actionType === 'CLICK') {
                  el.focus && el.focus();
                  el.click();
                  return JSON.stringify({ ok: true, message: 'Clicked ' + (el.innerText || el.id || selector).toString().slice(0, 48) });
                }

                if (actionType === 'TYPE') {
                  el.focus && el.focus();
                  const proto = el.tagName === 'TEXTAREA' ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
                  const nativeSetter = Object.getOwnPropertyDescriptor(proto, 'value')?.set;
                  if (nativeSetter) {
                    nativeSetter.call(el, val);
                  } else {
                    el.value = val;
                  }
                  el.dispatchEvent(new Event('input', { bubbles: true }));
                  el.dispatchEvent(new Event('change', { bubbles: true }));
                  return JSON.stringify({ ok: true, message: 'Typed text into ' + (el.id || el.name || selector) });
                }

                if (actionType === 'SELECT') {
                  let matched = false;
                  const lowerVal = val.toLowerCase();
                  for (const opt of Array.from(el.options || [])) {
                    if (opt.value.toLowerCase() === lowerVal || opt.text.toLowerCase() === lowerVal || opt.text.toLowerCase().includes(lowerVal)) {
                      el.value = opt.value;
                      matched = true;
                      break;
                    }
                  }
                  if (!matched) {
                    return JSON.stringify({ ok: false, message: 'Option not found: ' + val });
                  }
                  el.dispatchEvent(new Event('change', { bubbles: true }));
                  return JSON.stringify({ ok: true, message: 'Selected "' + val + '"' });
                }

                if (actionType === 'CHECK' || actionType === 'UNCHECK') {
                  const desired = actionType === 'CHECK';
                  if (el.checked !== desired) {
                    el.click();
                    if (el.checked !== desired) {
                      el.checked = desired;
                      el.dispatchEvent(new Event('input', { bubbles: true }));
                      el.dispatchEvent(new Event('change', { bubbles: true }));
                    }
                  }
                  return JSON.stringify({ ok: true, message: (desired ? 'Checked ' : 'Unchecked ') + (el.id || selector) });
                }

                return JSON.stringify({ ok: false, message: 'Unsupported action type: ' + actionType });
              } catch (err) {
                return JSON.stringify({ ok: false, message: 'Script error: ' + String(err) });
              }
            })();
        """.trimIndent()
    }

    fun parseActionResult(rawEvalResult: String): DomActionResult {
        val unwrapped = unquoteWebViewResult(rawEvalResult)
            ?: return DomActionResult(false, "Empty browser response.")
        return try {
            val json = JSONObject(unwrapped)
            DomActionResult(
                ok = json.optBoolean("ok", false),
                message = json.optString("message", "Completed"),
                extractedText = json.optString("extractedText", "")
            )
        } catch (_: Exception) {
            DomActionResult(false, "Failed to parse action response.")
        }
    }

    private fun unquoteWebViewResult(raw: String): String? {
        if (raw.isBlank() || raw == "null") return null
        return try {
            // evaluateJavascript returns a JSON-encoded string literal.
            org.json.JSONTokener(raw).nextValue().toString()
        } catch (_: Exception) {
            raw
        }
    }

    fun summarizeSnapshotForPrompt(snapshot: DomSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine("PAGE_TITLE: ${snapshot.title}")
        sb.appendLine("PAGE_URL: ${snapshot.url}")
        sb.appendLine("REDACTED_SENSITIVE_FIELDS: ${snapshot.redactedCount}")
        if (snapshot.headings.isNotEmpty()) {
            sb.appendLine("HEADINGS:")
            snapshot.headings.forEach { sb.appendLine("- $it") }
        }
        sb.appendLine("VISIBLE_TEXT:")
        sb.appendLine(snapshot.visibleText.take(3200))
        sb.appendLine("INTERACTIVE_ELEMENTS:")
        snapshot.elements.filter { !it.sensitiveBlocked }.forEach { el ->
            val extras = buildString {
                if (el.options.isNotEmpty()) append(" options=${el.options.joinToString("|")}")
                if (el.value.isNotBlank()) append(" value=\"${el.value}\"")
                if (el.checked) append(" checked=true")
                if (el.placeholder.isNotBlank()) append(" placeholder=\"${el.placeholder}\"")
            }
            sb.appendLine("[${el.index}] <${el.tag} type=${el.type}> selector=\"${el.selector}\" label=\"${el.label}\"$extras")
        }
        return sb.toString()
    }
}
