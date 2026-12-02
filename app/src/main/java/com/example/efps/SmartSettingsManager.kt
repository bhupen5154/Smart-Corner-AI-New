package com.example.efps

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Manages eFPS Gujarat Smart Auto Clicker settings and script generation.
 * Features a Master Switch (ON/OFF) and individual switches matching the Chrome Extension (e-FPS ASSIST v1.2.1).
 */
class SmartSettingsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("efps_smart_clicker_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_MASTER_ENABLED = "masterEnabled"
        const val KEY_AUTO_MONTH = "autoMonth"
        const val KEY_AUTO_CARD_FILL = "autoCardFill"
        const val KEY_AUTO_MEMBER_NEXT = "autoMemberNext"
        const val KEY_AUTO_ENTITLEMENT_NEXT = "autoEntitlementNext"
        const val KEY_AUTO_SUMMARY_PAYMENT = "autoSummaryPayment"
        const val KEY_AUTO_CASH_BILL = "autoCashBill"
        const val KEY_AUTO_CONSENT_TICK = "autoConsentTick"
        const val KEY_AUTO_MANTRA_DEVICE = "autoMantraDevice"
        const val KEY_AUTO_FIRST_BILL_ROW = "autoFirstBillRow"
        const val KEY_AUTO_SEARCH_AGAIN_ON_PRINT = "autoSearchAgainOnPrint"
        const val KEY_AUTO_REFRESH_5MIN = "autoRefresh5Min"
        const val KEY_AUTO_SAME_MEMBER_ON_STATE_SCHEME = "autoSameMemberOnStateScheme"
        const val KEY_ANTI_FREEZE = "antiFreeze"

        @Volatile
        var sessionMasterEnabled: Boolean = false

        @Volatile
        var isSessionRewardUnlocked: Boolean = false

        @Volatile
        var userManuallyPausedInSession: Boolean = false

        @Volatile
        var unlockedViaSubscription: Boolean = false

        fun resetSession() {
            sessionMasterEnabled = false
            isSessionRewardUnlocked = false
            userManuallyPausedInSession = false
            unlockedViaSubscription = false
        }
    }

    var isMasterEnabled: Boolean
        get() = sessionMasterEnabled
        set(value) {
            sessionMasterEnabled = value
        }

    fun isEffectivelyUnlocked(context: Context): Boolean {
        return isSessionRewardUnlocked || EfpsSubscriptionManager.isEfpsPremiumActive(context)
    }

    fun syncWithSubscription(context: Context) {
        if (EfpsSubscriptionManager.isEfpsPremiumActive(context)) {
            unlockedViaSubscription = true
            isSessionRewardUnlocked = true
            if (!userManuallyPausedInSession) {
                sessionMasterEnabled = true
            }
        } else if (unlockedViaSubscription) {
            unlockedViaSubscription = false
            isSessionRewardUnlocked = false
            sessionMasterEnabled = false
            userManuallyPausedInSession = false
        }
    }

    fun unlockSessionAndEnable() {
        isSessionRewardUnlocked = true
        userManuallyPausedInSession = false
        sessionMasterEnabled = true
    }

    fun getBoolean(key: String, defaultVal: Boolean = true): Boolean {
        return prefs.getBoolean(key, defaultVal)
    }

    fun setBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun getSettingsJsonObject(): JSONObject {
        val json = JSONObject()
        json.put(KEY_MASTER_ENABLED, isMasterEnabled)
        json.put(KEY_AUTO_MONTH, getBoolean(KEY_AUTO_MONTH))
        json.put(KEY_AUTO_CARD_FILL, getBoolean(KEY_AUTO_CARD_FILL))
        json.put(KEY_AUTO_MEMBER_NEXT, getBoolean(KEY_AUTO_MEMBER_NEXT))
        json.put(KEY_AUTO_ENTITLEMENT_NEXT, getBoolean(KEY_AUTO_ENTITLEMENT_NEXT))
        json.put(KEY_AUTO_SUMMARY_PAYMENT, getBoolean(KEY_AUTO_SUMMARY_PAYMENT))
        json.put(KEY_AUTO_CASH_BILL, getBoolean(KEY_AUTO_CASH_BILL))
        json.put(KEY_AUTO_CONSENT_TICK, getBoolean(KEY_AUTO_CONSENT_TICK))
        json.put(KEY_AUTO_MANTRA_DEVICE, getBoolean(KEY_AUTO_MANTRA_DEVICE))
        json.put(KEY_AUTO_FIRST_BILL_ROW, getBoolean(KEY_AUTO_FIRST_BILL_ROW))
        json.put(KEY_AUTO_SEARCH_AGAIN_ON_PRINT, getBoolean(KEY_AUTO_SEARCH_AGAIN_ON_PRINT))
        json.put(KEY_AUTO_REFRESH_5MIN, getBoolean(KEY_AUTO_REFRESH_5MIN))
        json.put(KEY_AUTO_SAME_MEMBER_ON_STATE_SCHEME, getBoolean(KEY_AUTO_SAME_MEMBER_ON_STATE_SCHEME))
        json.put(KEY_ANTI_FREEZE, getBoolean(KEY_ANTI_FREEZE))
        return json
    }

    fun getSettingsJsonString(): String = getSettingsJsonObject().toString()

    /**
     * Generates the client-side JavaScript that executes the auto-click actions
     * based on the exact, high-performance logic of e-FPS ASSIST v1.2.1, respecting Master and Individual switches.
     */
    fun getInjectedScript(): String {
        val settingsJson = getSettingsJsonString()
        return """
            (function() {
                try {
                    window._efps_smart_settings = $settingsJson;
                    if (window._efps_smart_initialized) {
                        if (typeof window._efps_run_smart === 'function') {
                            window._efps_run_smart();
                        }
                        return;
                    }
                    window._efps_smart_initialized = true;

                    let hasClickedInStep = false;
                    let searchAgainInterval = null;
                    let cardListenersAttached = false;
                    let memberListenersAttached = false;
                    let printListenersAttached = false;
                    let deterrentsApplied = false;
                    let keepAlivePingInterval = null;

                    const clickedKeys = new Set();
                    const STORAGE_KEY_CARD = "efps_last_ration_card_no";
                    const STORAGE_KEY_NFSA_MEMBER = "efps_last_nfsa_selected_member";
                    const FIVE_MINUTES_MS = 5 * 60 * 1000;

                    function getSettings() {
                        return window._efps_smart_settings || {};
                    }

                    function getUrl() {
                        return window.location.href || "";
                    }

                    function applyInteractionDeterrents() {
                        const s = getSettings();
                        const isAntiFreezeOn = Boolean(s.masterEnabled && s.antiFreeze);
                        let style = document.getElementById("efps-deterrent-style");
                        if (isAntiFreezeOn) {
                            if (!style) {
                                style = document.createElement("style");
                                style.id = "efps-deterrent-style";
                                style.textContent = "body, body *:not(input):not(textarea):not([contenteditable='true']) { -webkit-user-select: none !important; -moz-user-select: none !important; -ms-user-select: none !important; user-select: none !important; -webkit-touch-callout: none !important; }";
                                (document.head || document.documentElement).appendChild(style);
                            }
                        } else {
                            if (style && style.parentNode) {
                                style.parentNode.removeChild(style);
                            }
                        }

                        if (deterrentsApplied) return;
                        deterrentsApplied = true;

                        document.addEventListener("contextmenu", (e) => {
                            const curS = getSettings();
                            if (curS.masterEnabled && curS.antiFreeze) {
                                e.preventDefault();
                            }
                        }, { capture: true });

                        document.addEventListener("selectstart", (e) => {
                            const curS = getSettings();
                            if (curS.masterEnabled && curS.antiFreeze) {
                                const tag = e.target && e.target.tagName ? e.target.tagName.toLowerCase() : "";
                                if (tag !== "input" && tag !== "textarea") {
                                    e.preventDefault();
                                }
                            }
                        }, { capture: true });
                    }

                    function isRationCardBillingPage() {
                        const currentUrl = getUrl();
                        if (currentUrl.includes("eFPSBill") || currentUrl.includes("/webBillingApp8")) return true;
                        const bodyText = document.body ? (document.body.textContent || "") : "";
                        return (
                            bodyText.includes("રેશન કાર્ડ નંબર નાખો") ||
                            bodyText.includes("Enter Ration Card No")
                        );
                    }

                    function forceClickElement(el) {
                        if (!el) return;
                        try {
                            el.scrollIntoView({ behavior: "instant", block: "center" });
                            el.focus();
                            el.dispatchEvent(new MouseEvent("mousedown", { bubbles: true, cancelable: true, view: window }));
                            el.dispatchEvent(new MouseEvent("mouseup", { bubbles: true, cancelable: true, view: window }));
                            el.click();
                        } catch (e) {
                            try { el.click(); } catch (err) {}
                        }
                    }

                    function clickElementByText(texts, stepKey = "default") {
                        if (hasClickedInStep || clickedKeys.has(stepKey)) return false;

                        const elements = document.querySelectorAll(
                            'button, input[type="submit"], input[type="button"], a, div[role="button"], span[role="button"]'
                        );

                        for (const el of elements) {
                            if (el.offsetParent === null) continue;
                            const label = (el.innerText || el.value || el.textContent || "").replace(/\s+/g, " ").trim();
                            for (const t of texts) {
                                if (label.includes(t)) {
                                    hasClickedInStep = true;
                                    clickedKeys.add(stepKey);
                                    forceClickElement(el);
                                    return true;
                                }
                            }
                        }
                        return false;
                    }

                    function triggerSearchAgain() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoSearchAgainOnPrint) return false;

                        const searchAgainEls = Array.from(
                            document.querySelectorAll('button, input[type="submit"], input[type="button"], a, div[role="button"], span[role="button"]')
                        );
                        const searchAgainBtn = searchAgainEls.find((el) => {
                            const text = (el.innerText || el.value || el.textContent || "").trim();
                            return text.includes("ફરીથિ રેશન કાર્ડની વિગત શોધો") || text.includes("ફરીથી રેશન કાર્ડની વિગત શોધો");
                        });

                        if (searchAgainBtn) {
                            forceClickElement(searchAgainBtn);
                            if (searchAgainInterval) {
                                clearInterval(searchAgainInterval);
                                searchAgainInterval = null;
                            }
                            return true;
                        }
                        return false;
                    }

                    function looksLikeCardInput(inp) {
                        if (!inp || inp.offsetParent === null) return false;
                        const meta = (
                            (inp.id || "") + " " +
                            (inp.name || "") + " " +
                            (inp.placeholder || "") + " " +
                            (inp.getAttribute("aria-label") || "")
                        ).toLowerCase();

                        const excluded = ["month", "date", "year", "otp", "captcha", "mobile", "phone", "qty", "quantity", "amount"];
                        if (excluded.some((k) => meta.includes(k))) return false;

                        return (
                            meta.includes("card") ||
                            meta.includes("ration") ||
                            meta.includes("rc") ||
                            inp.maxLength === 10 ||
                            inp.maxLength === 12
                        );
                    }

                    function saveCurrentPageSnapshot() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoCardFill || !isRationCardBillingPage()) return;
                        const inputs = Array.from(
                            document.querySelectorAll('input[type="text"], input[type="number"], input:not([type])')
                        );
                        const cardInput = inputs.find((inp) => looksLikeCardInput(inp) && (inp.value || "").trim().length >= 6);
                        if (cardInput) {
                            try { localStorage.setItem(STORAGE_KEY_CARD, cardInput.value.trim()); } catch(e) {}
                        }
                    }

                    function handleRationCardSaveAndFill() {
                        if (!isRationCardBillingPage()) return;

                        const inputs = Array.from(
                            document.querySelectorAll('input[type="text"], input[type="number"], input:not([type])')
                        );

                        if (!cardListenersAttached) {
                            cardListenersAttached = true;
                            inputs.forEach((inp) => {
                                const saveVal = () => {
                                    const s = getSettings();
                                    if (!s.masterEnabled || !s.autoCardFill) return;
                                    const val = (inp.value || "").trim();
                                    if (val.length >= 6 && looksLikeCardInput(inp)) {
                                        try { localStorage.setItem(STORAGE_KEY_CARD, val); } catch(e) {}
                                    }
                                };
                                inp.addEventListener("input", saveVal);
                                inp.addEventListener("change", saveVal);
                                inp.addEventListener("blur", saveVal);
                            });

                            document.addEventListener("click", (e) => {
                                const s = getSettings();
                                if (!s.masterEnabled || !s.autoCardFill) return;
                                const btn = e.target.closest('button, input[type="submit"], input[type="button"], a');
                                if (btn) {
                                    const txt = (btn.innerText || btn.value || "").trim();
                                    if (txt.includes("રેશન કાર્ડની વિગત શોધો") || txt.includes("શોધો")) {
                                        const cardInput = inputs.find((i) => looksLikeCardInput(i) && (i.value || "").trim().length >= 6);
                                        if (cardInput) {
                                            try { localStorage.setItem(STORAGE_KEY_CARD, cardInput.value.trim()); } catch(e) {}
                                        }
                                    }
                                }
                            });
                        }

                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoCardFill) return;

                        const currentUrl = getUrl();
                        let savedCard = null;
                        try { savedCard = localStorage.getItem(STORAGE_KEY_CARD); } catch(e) {}
                        if (
                            savedCard &&
                            !currentUrl.includes("BillPrint") &&
                            !currentUrl.includes("MakePayment") &&
                            !currentUrl.includes("RePrintBill")
                        ) {
                            const targetInput = inputs.find((inp) => looksLikeCardInput(inp) && (inp.value || "").trim() === "");
                            if (targetInput && targetInput.value !== savedCard) {
                                targetInput.value = savedCard;
                                targetInput.dispatchEvent(new Event("input", { bubbles: true }));
                                targetInput.dispatchEvent(new Event("change", { bubbles: true }));
                            }
                        }
                    }

                    function autoSelectCurrentMonth() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoMonth) return;

                        const selects = document.querySelectorAll("select");
                        const now = new Date();
                        const currentMonthNum = String(now.getMonth() + 1);
                        const currentMonthPadded = currentMonthNum.padStart(2, "0");
                        const currentYear = String(now.getFullYear());
                        const monthNames = [
                            "January", "February", "March", "April", "May", "June",
                            "July", "August", "September", "October", "November", "December"
                        ];
                        const gujaratiMonths = [
                            "જાન્યુઆરી", "ફેબ્રુઆરી", "માર્ચ", "એપ્રિલ", "મે", "જૂન",
                            "જુલાઈ", "ઑગસ્ટ", "સપ્ટેમ્બર", "ઑક્ટોબર", "નવેમ્બર", "ડિસેમ્બર"
                        ];

                        const currentMonthName = monthNames[now.getMonth()];
                        const currentGujaratiMonth = gujaratiMonths[now.getMonth()];

                        selects.forEach((select) => {
                            const optionTexts = Array.from(select.options).map((o) => o.text || "");
                            const hasMonthLabel = optionTexts.some(
                                (txt) =>
                                    monthNames.some((m) => txt.toLowerCase().includes(m.toLowerCase())) ||
                                    gujaratiMonths.some((gm) => txt.includes(gm))
                            );

                            if (!hasMonthLabel) return;

                            const options = Array.from(select.options);

                            let matchedOpt = options.find((opt) => {
                                const t = (opt.text || "").toLowerCase();
                                return (
                                    (t.includes(currentMonthName.toLowerCase()) || opt.text.includes(currentGujaratiMonth)) &&
                                    opt.text.includes(currentYear)
                                );
                            });

                            if (!matchedOpt) {
                                matchedOpt = options.find((opt) => {
                                    const t = (opt.text || "").toLowerCase();
                                    return (
                                        opt.value === currentMonthNum ||
                                        opt.value === currentMonthPadded ||
                                        t.includes(currentMonthName.toLowerCase()) ||
                                        opt.text.includes(currentGujaratiMonth)
                                    );
                                });
                            }

                            if (matchedOpt && select.value !== matchedOpt.value) {
                                select.value = matchedOpt.value;
                                select.dispatchEvent(new Event("change", { bubbles: true }));
                            }
                        });
                    }

                    function isNfsaCurrentlyChecked() {
                        const bodyText = document.body ? (document.body.textContent || "") : "";
                        const radios = Array.from(document.querySelectorAll('input[type="radio"]'));
                        const nfsaRadio = radios.find((r) => {
                            const containerText = (r.closest("label, td, div, span") || r.parentElement)?.innerText || "";
                            return containerText.includes("NFSA") && containerText.includes("વિનામૂલ્યે");
                        });
                        if (nfsaRadio) return Boolean(nfsaRadio.checked);
                        return bodyText.includes("NFSA વિનામૂલ્યે");
                    }

                    function extractMemberIdentifier(container) {
                        if (!container) return "";
                        const rawText = (container.innerText || "").replace(/\s+/g, " ").trim();
                        const aadhaarMatch = rawText.match(/(?:X{2,4}[-\s]?){2}\d{4}|\b\d{4}[-\s]?\d{4}[-\s]?\d{4}\b/);
                        if (aadhaarMatch) {
                            return aadhaarMatch[0].replace(/\s+/g, " ").trim();
                        }
                        const cells = Array.from(container.querySelectorAll("td, th"));
                        if (cells.length > 0) {
                            return (cells[0].innerText || "").replace(/\s+/g, " ").trim();
                        }
                        return rawText.slice(0, 80);
                    }

                    function saveSelectedNfsaMemberFromTarget(target) {
                        if (!target || !getUrl().includes("ValidateRationCardDetails")) return;
                        const container = target.closest("tr") || target.closest("label") || target.closest("div");
                        if (!container) return;

                        const text = (container.innerText || "").trim();
                        if (!text || text.includes("NFSA") || text.includes("રાજ્ય સરકાર")) return;

                        const identifier = extractMemberIdentifier(container);
                        if (identifier && identifier.length >= 4 && isNfsaCurrentlyChecked()) {
                            try { localStorage.setItem(STORAGE_KEY_NFSA_MEMBER, identifier); } catch(e) {}
                        }
                    }

                    function clickSavedMemberOnStateScheme() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoSameMemberOnStateScheme) return false;
                        if (!getUrl().includes("ValidateRationCardDetails")) return false;
                        if (clickedKeys.has("stateSchemeMember")) return false;

                        let savedMember = "";
                        try { savedMember = (localStorage.getItem(STORAGE_KEY_NFSA_MEMBER) || "").trim(); } catch(e) {}
                        if (!savedMember) return false;

                        const rows = Array.from(document.querySelectorAll("table tr")).filter((tr) => {
                            const hasHeaders = tr.querySelectorAll("th").length > 0;
                            const txt = (tr.innerText || "").trim();
                            return !hasHeaders && txt.length > 3 && !txt.includes("NFSA") && !txt.includes("રાજ્ય સરકાર");
                        });

                        const matchedRow = rows.find((tr) => {
                            const normalizedRowText = (tr.innerText || "").replace(/\s+/g, " ").trim();
                            return normalizedRowText.includes(savedMember);
                        });

                        if (!matchedRow) return false;

                        clickedKeys.add("stateSchemeMember");
                        const radio = matchedRow.querySelector('input[type="radio"]');
                        const clickableChild = matchedRow.querySelector("a, button, input[type='button'], input[type='submit'], label");
                        const firstCell = matchedRow.querySelector("td");

                        if (radio) {
                            if (!radio.checked) {
                                forceClickElement(radio);
                                if (!radio.checked) {
                                    radio.checked = true;
                                    radio.dispatchEvent(new Event("change", { bubbles: true }));
                                }
                            }
                        } else if (clickableChild) {
                            forceClickElement(clickableChild);
                        } else if (firstCell) {
                            forceClickElement(firstCell);
                        } else {
                            forceClickElement(matchedRow);
                        }

                        if (s.autoMemberNext) {
                            setTimeout(() => {
                                clickElementByText(["Next", "Submit", "આગળ", "વિગત"], "memberNextAfterStateScheme");
                            }, 500);
                        }
                        return true;
                    }

                    function watchMemberSelection() {
                        if (memberListenersAttached) return;
                        memberListenersAttached = true;

                        document.addEventListener("change", (e) => {
                            if (!e.target || !getUrl().includes("ValidateRationCardDetails")) return;
                            const s = getSettings();
                            if (!s.masterEnabled) return;

                            if (e.target.type === "radio") {
                                const containerText = (e.target.closest("label, td, div, span") || e.target.parentElement)?.innerText || "";

                                if (containerText.includes("રાજ્ય સરકારની યોજનાઓ") && e.target.checked) {
                                    if (s.autoSameMemberOnStateScheme) {
                                        setTimeout(() => {
                                            clickSavedMemberOnStateScheme();
                                        }, 350);
                                    }
                                    return;
                                }

                                if (!containerText.includes("NFSA") && !containerText.includes("રાજ્ય સરકાર")) {
                                    saveSelectedNfsaMemberFromTarget(e.target);

                                    if (s.autoMemberNext) {
                                        setTimeout(() => {
                                            clickElementByText(["Next", "Submit", "આગળ", "વિગત"], "memberNextOnSelect");
                                        }, 400);
                                    }
                                }
                            }
                        });

                        document.addEventListener("click", (e) => {
                            if (!getUrl().includes("ValidateRationCardDetails")) return;
                            const s = getSettings();
                            if (!s.masterEnabled) return;

                            const clickedEl = e.target.closest("tr, a, label, input[type='radio'], div, span");
                            if (!clickedEl) return;

                            const elText = (clickedEl.innerText || "").trim();
                            if (elText.includes("રાજ્ય સરકારની યોજનાઓ")) {
                                if (s.autoSameMemberOnStateScheme) {
                                    setTimeout(() => {
                                        clickSavedMemberOnStateScheme();
                                    }, 400);
                                }
                                return;
                            }

                            const row = e.target.closest("tr, a, label");
                            if (row) {
                                const text = row.innerText || "";
                                if (!text.includes("NFSA") && !text.includes("રાજ્ય સરકાર") && text.trim().length > 3) {
                                    saveSelectedNfsaMemberFromTarget(row);

                                    if (s.autoMemberNext) {
                                        setTimeout(() => {
                                            clickElementByText(["Next", "Submit", "આગળ"], "memberNextOnClick");
                                        }, 500);
                                    }
                                }
                            }
                        });
                    }

                    function handleEntitlementStep() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoEntitlementNext) return;
                        if (getUrl().includes("GetEntitlement")) {
                            setTimeout(() => {
                                const curS = getSettings();
                                if (curS.masterEnabled && curS.autoEntitlementNext) {
                                    clickElementByText(["Next »", "Next"], "entitlementNext");
                                }
                            }, 600);
                        }
                    }

                    function handleSummaryStep() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoSummaryPayment || clickedKeys.has("summaryPayment")) return;
                        if (!getUrl().includes("GetSummaryEntitlement")) return;

                        setTimeout(() => {
                            const curS = getSettings();
                            if (!curS.masterEnabled || !curS.autoSummaryPayment || hasClickedInStep || clickedKeys.has("summaryPayment")) return;

                            const candidates = Array.from(
                                document.querySelectorAll('button, input[type="submit"], input[type="button"], a, div[role="button"], span[role="button"]')
                            );

                            const paymentBtn = candidates.find((el) => {
                                if (el.offsetParent === null) return false;
                                const txt = (el.innerText || el.value || el.textContent || "").replace(/\s+/g, " ").trim();
                                return txt === "Payment »" || txt === "Payment" || txt.startsWith("Payment");
                            });

                            if (paymentBtn) {
                                hasClickedInStep = true;
                                clickedKeys.add("summaryPayment");
                                forceClickElement(paymentBtn);
                            }
                        }, 600);
                    }

                    function handleMakePaymentStep() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoCashBill) return;
                        const bodyText = document.body ? (document.body.textContent || "") : "";
                        if (getUrl().includes("MakePayment") || bodyText.includes("કૅશ બીલ બનાવો")) {
                            setTimeout(() => {
                                const curS = getSettings();
                                if (curS.masterEnabled && curS.autoCashBill) {
                                    clickElementByText(["કૅશ બીલ બનાવો", "કેશ બીલ બનાવો", "કૅશ બીલ"], "cashBill");
                                }
                            }, 800);
                        }
                    }

                    function handleConsentCheckbox() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoConsentTick) return;
                        if (getUrl().includes("ConsentValidation")) {
                            setTimeout(() => {
                                const curS = getSettings();
                                if (!curS.masterEnabled || !curS.autoConsentTick) return;
                                const checkboxes = document.querySelectorAll('input[type="checkbox"]');
                                checkboxes.forEach((cb) => {
                                    if (!cb.checked) {
                                        cb.click();
                                        if (!cb.checked) {
                                            cb.checked = true;
                                            cb.dispatchEvent(new Event("change", { bubbles: true }));
                                            cb.dispatchEvent(new Event("click", { bubbles: true }));
                                        }
                                    }
                                });
                            }, 500);
                        }
                    }

                    function handleDeviceSelectionStep() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoMantraDevice || clickedKeys.has("mantraDevice")) return;
                        const bodyText = document.body ? (document.body.textContent || "") : "";
                        if (getUrl().includes("AadhaarDeviceSelection") || bodyText.includes("Device Selection")) {
                            setTimeout(() => {
                                const curS = getSettings();
                                if (!curS.masterEnabled || !curS.autoMantraDevice || clickedKeys.has("mantraDevice")) return;

                                const elements = Array.from(
                                    document.querySelectorAll('button, input[type="submit"], input[type="button"], a, div[role="button"], span[role="button"]')
                                );

                                const mantraBtn = elements.find((el) => {
                                    if (el.offsetParent === null) return false;
                                    const text = (el.innerText || el.value || el.textContent || "").replace(/\s+/g, " ").trim();
                                    return text === "Mantra Device" || text.startsWith("Mantra Device");
                                });

                                if (mantraBtn) {
                                    clickedKeys.add("mantraDevice");
                                    forceClickElement(mantraBtn);
                                }
                            }, 600);
                        }
                    }

                    function handleFirstBillRowClick() {
                        const s = getSettings();
                        if (!s.masterEnabled || !s.autoFirstBillRow || hasClickedInStep || clickedKeys.has("firstBillRow")) return;
                        const bodyText = document.body ? (document.body.textContent || "") : "";
                        if (getUrl().includes("RePrintBill") || bodyText.includes("બીલ પ્રીંન્ટ કરવા બીલ ઉપર ક્લીક કરો")) {
                            setTimeout(() => {
                                const curS = getSettings();
                                if (!curS.masterEnabled || !curS.autoFirstBillRow || hasClickedInStep || clickedKeys.has("firstBillRow")) return;

                                const rows = Array.from(document.querySelectorAll("table tr")).filter((tr) => {
                                    const hasHeaders = tr.querySelectorAll("th").length > 0;
                                    const cellsText = (tr.innerText || "").trim();
                                    return !hasHeaders && cellsText.length > 0;
                                });

                                if (rows.length > 0) {
                                    const firstRow = rows[0];
                                    const clickableChild = firstRow.querySelector("a, button, input[type='button'], input[type='submit']");
                                    const firstCell = firstRow.querySelector("td");

                                    hasClickedInStep = true;
                                    clickedKeys.add("firstBillRow");
                                    if (clickableChild) {
                                        forceClickElement(clickableChild);
                                    } else if (firstCell) {
                                        forceClickElement(firstCell);
                                    } else {
                                        forceClickElement(firstRow);
                                    }
                                }
                            }, 800);
                        }
                    }

                    function handlePrintToSearchAgain() {
                        if (printListenersAttached) return;
                        const bodyText = document.body ? (document.body.textContent || "") : "";
                        if (getUrl().includes("BillPrint") || bodyText.includes("પ્રીંટ બીલ")) {
                            printListenersAttached = true;
                            const startSearchingClick = () => {
                                const s = getSettings();
                                if (!s.masterEnabled || !s.autoSearchAgainOnPrint) return;
                                triggerSearchAgain();
                                if (!searchAgainInterval) {
                                    let attempts = 0;
                                    searchAgainInterval = setInterval(() => {
                                        attempts++;
                                        const curS = getSettings();
                                        if (!curS.masterEnabled || !curS.autoSearchAgainOnPrint || triggerSearchAgain() || attempts > 25) {
                                            clearInterval(searchAgainInterval);
                                            searchAgainInterval = null;
                                        }
                                    }, 300);
                                }
                            };

                            document.addEventListener("click", (e) => {
                                const s = getSettings();
                                if (!s.masterEnabled || !s.autoSearchAgainOnPrint) return;
                                const target = e.target.closest('button, input[type="submit"], input[type="button"], a, div[role="button"], span[role="button"]');
                                if (!target) return;
                                const label = (target.innerText || target.value || target.textContent || "").trim();
                                if (label.includes("પ્રીંટ બીલ") || label.includes("પ્રિન્ટ બીલ")) {
                                    setTimeout(startSearchingClick, 300);
                                }
                            });

                            window.addEventListener("afterprint", () => {
                                setTimeout(startSearchingClick, 300);
                            });
                        }
                    }

                    function setupFiveMinAutoRefresh() {
                        if (keepAlivePingInterval) {
                            clearInterval(keepAlivePingInterval);
                            keepAlivePingInterval = null;
                        }
                        const s = getSettings();
                        if (s.masterEnabled && s.autoRefresh5Min) {
                            keepAlivePingInterval = setInterval(() => {
                                const curS = getSettings();
                                if (!curS.masterEnabled || !curS.autoRefresh5Min) return;
                                try {
                                    const pingUrl = getUrl();
                                    fetch(pingUrl, {
                                        method: "GET",
                                        credentials: "include",
                                        cache: "no-store"
                                    }).then((res) => {
                                        console.log("[eFPS Smart] 5-min session keep-alive status:", res.status);
                                    }).catch((err) => {
                                        console.warn("[eFPS Smart] 5-min ping error:", err);
                                    });
                                } catch(e) {}
                            }, FIVE_MINUTES_MS);
                        }
                    }

                    function runAll() {
                        const s = getSettings();
                        if (!s.masterEnabled) {
                            if (keepAlivePingInterval) {
                                clearInterval(keepAlivePingInterval);
                                keepAlivePingInterval = null;
                            }
                            return;
                        }

                        hasClickedInStep = false;
                        applyInteractionDeterrents();
                        setupFiveMinAutoRefresh();
                        handleRationCardSaveAndFill();
                        autoSelectCurrentMonth();
                        watchMemberSelection();
                        handleEntitlementStep();
                        handleSummaryStep();
                        handleMakePaymentStep();
                        handleConsentCheckbox();
                        handleDeviceSelectionStep();
                        handleFirstBillRowClick();
                        handlePrintToSearchAgain();
                    }

                    document.addEventListener("visibilitychange", () => {
                        if (document.visibilityState === "hidden") {
                            saveCurrentPageSnapshot();
                        }
                    });

                    window.addEventListener("pagehide", () => {
                        saveCurrentPageSnapshot();
                    });

                    window._efps_run_smart = function() {
                        runAll();
                    };

                    window._efps_update_settings = function(newSettings) {
                        const oldSettings = window._efps_smart_settings || {};
                        window._efps_smart_settings = newSettings;
                        Object.keys(newSettings).forEach((k) => {
                            if (newSettings[k] === true && oldSettings[k] !== true) {
                                clickedKeys.clear();
                            }
                        });
                        runAll();
                    };

                    // Dynamic MutationObserver to catch partial page updates/AJAX transitions instantly
                    if (!window._efps_mutation_observer && window.MutationObserver) {
                        let debounceTimer = null;
                        window._efps_mutation_observer = new MutationObserver(() => {
                            if (debounceTimer) clearTimeout(debounceTimer);
                            debounceTimer = setTimeout(() => {
                                runAll();
                            }, 300);
                        });
                        window._efps_mutation_observer.observe(document.documentElement || document.body, {
                            childList: true,
                            subtree: true
                        });
                    }

                    if (document.readyState === "complete" || document.readyState === "interactive") {
                        runAll();
                    } else {
                        window.addEventListener("load", runAll, { once: true });
                    }

                } catch (e) {
                    console.error("eFPS Smart Clicker Error:", e);
                }
            })();
        """.trimIndent()
    }
}
