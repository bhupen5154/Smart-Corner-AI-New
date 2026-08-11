# Privacy Policy for Smart Corner AI

**Effective Date:** August 11, 2026  
**Last Updated:** August 11, 2026  
**Developer Name:** Bhupen Gamit  
**Developer Email:** shipu8347@gmail.com  
**Application Name:** Smart Corner AI  
**Package Name:** `com.bgs.smartcorner`  

---

## 1. Introduction & Overview

Welcome to **Smart Corner AI** ("we," "our," or "us"), developed by **Bhupen Gamit**. Smart Corner AI is an all-in-one productivity and artificial intelligence toolkit providing users with 10 powerful utilities, including AI Photo Enhancer, AI Background Remover, Passport Size Photo Maker, Photo Unblur & Restore, Low-Light Night Photo Enhancer, Image Compressor & Resizer, Image to PDF Converter, Smart Multi-Calculator, and Gemini AI Assistant.

We prioritize your privacy above all else. This Privacy Policy explains clearly how we handle, process, and protect your information, photographs, and media when you use our mobile application. 

This policy is strictly formulated to comply with **Google Play Developer Policies**, Google Play Console Data Safety requirements, the General Data Protection Regulation (GDPR), the California Consumer Privacy Act (CCPA), and the Digital Personal Data Protection (DPDP) Act of India.

---

## 2. Information We Collect & Device Permissions

Smart Corner AI is designed with a **privacy-first, data-minimization architecture**. We do NOT require user account registration, login credentials, passwords, or personal identity profiles to use the app.

### A. Device Permissions Requested
To deliver requested features, the app may request access to specific device capabilities:

* **Camera (`android.permission.CAMERA`):** Required only when you explicitly choose to take a real-time photo within the app (e.g., capturing a photo for Passport Photo Maker or AI Photo Enhancer).
* **Photos & Media Access (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`):** Required only when you choose to select an existing image from your device gallery for enhancement, compression, or PDF conversion.
* **Storage Write Access (`WRITE_EXTERNAL_STORAGE`):** Required on supported Android versions to save output images and converted PDF files directly into your device's internal storage (`Pictures/Smart Corner`).
* **Internet Access (`android.permission.INTERNET`):** Required to connect to cloud AI processing providers (Replicate AI and Google Gemini API) over secure HTTPS channels.

### B. Information We DO NOT Collect
* We do **NOT** collect your name, phone number, physical address, or contact list.
* We do **NOT** collect sensitive personal identifiers, location history, or biometric facial templates.
* We do **NOT** sell, trade, rent, or lease any user data or user photos to third-party data brokers, marketing firms, or advertising networks.

---

## 3. AI Data Handling & Third-Party Cloud Services

Smart Corner AI incorporates cutting-edge AI technologies to provide image enhancement and smart assistance tools across its 10 feature cards:

### A. Replicate AI API (Photo Enhancement & Restoration)
* **Usage:** For features including *AI Photo Enhancer*, *Photo Unblur & Restore*, *AI Background Remover*, and *Low-Light Night Photo Enhancer*, selected photos are processed using state-of-the-art AI models hosted on Replicate AI infrastructure (e.g., CodeFormer model `sczhou/codeformer`).
* **Data Transmission & Security:** Photos selected by the user are transmitted securely over TLS 256-bit encrypted HTTPS pipelines directly to Replicate API endpoints.
* **Transient Processing:** Replicate AI processes image data temporarily in volatile memory (RAM) solely for generating the output image. 
* **Zero Storage & Training:** **Your uploaded photos are NEVER stored permanently on Replicate servers and are NEVER used to train public or private AI models.** Processed files are automatically purged immediately after generation.

### B. Google Gemini AI API (Smart AI Assistant & Utilities)
* **Usage:** For text generation, image query analysis, and smart utility calculations powered by Gemini AI.
* **Data Handling:** Queries submitted to the Gemini AI tool are sent securely over encrypted Google APIs. Google processes these requests in accordance with Google Cloud Privacy Standards. Inputs are strictly utilized to respond to your prompt.

### C. Local On-Device Utilities
* **Usage:** Tools like *Image Compressor & Resizer*, *Image to PDF Converter*, and *Smart Multi-Calculator* operate **100% locally on your device**. No photos, files, or numbers processed in these tools leave your phone.

---

## 4. Photo & Media Data Privacy Protection

* **User Ownership:** You retain 100% ownership and copyright of all photos, documents, and content you process using Smart Corner AI.
* **Local Storage:** All enhanced photos, passport photos, compressed images, and created PDFs are saved locally on your phone in the dedicated `Pictures/Smart Corner` directory.
* **No Facial Recognition / Biometrics:** The facial restoration models (such as CodeFormer) analyze pixel patterns to reduce noise and sharpen features. They do **NOT** extract facial recognition templates, identity profiles, or biometric databases.

---

## 5. Third-Party Libraries & Services

Our application integrates a minimal set of industry-standard software development kits (SDKs) and APIs to function properly:

1. **Replicate AI (Replicate Inc.):** Cloud AI model execution provider for photo restoration and unblurring.  
   *Privacy Policy:* [https://replicate.com/privacy](https://replicate.com/privacy)
2. **Google Gemini API & Google Firebase Services (Google LLC):** Cloud AI intelligence and basic app crash diagnostics.  
   *Privacy Policy:* [https://policies.google.com/privacy](https://policies.google.com/privacy)
3. **Android Jetpack & Kotlin Frameworks (Google LLC):** Core Android platform runtime.

---

## 6. Data Retention & User Data Deletion

* **Cloud Processing Data:** As stated, cloud AI servers purge uploaded images immediately after rendering the enhanced output. No user photos are retained in the cloud.
* **On-Device Data:** All output photos and generated PDFs are saved on your local device storage. You can edit, share, or delete these files at any time using your device's built-in File Manager or Gallery app.
* **Data Deletion Request:** Because we do not store your data on external databases or maintain user accounts, deleting the app from your device automatically removes all app-specific cached files.

---

## 7. Security Standards

We implement strict technical and organizational safeguards:
* **HTTPS/TLS Encryption:** All communications with third-party AI APIs are enforced via HTTPS using 256-bit Transport Layer Security (TLS) encryption.
* **Sandboxed Execution:** Android system sandbox permissions prevent unauthorized access to your files by other applications.
* **Secure Key Management:** API credentials are protected and obfuscated to prevent key extraction.

---

## 8. Children's Privacy (COPPA Compliance)

Smart Corner AI is a general audience productivity application. It is **NOT** directed at children under the age of 13 (or under 16 in the EU). We do not knowingly collect personal information from children. If you are a parent or guardian and believe your child has provided personal information to us, please contact us immediately at **shipu8347@gmail.com**, and we will take immediate measures to ensure data protection.

---

## 9. Your Privacy Rights (GDPR / CCPA / DPDP India)

Depending on your jurisdiction, you have specific rights regarding your personal data:
* **Right to Access & Control:** You have full control over the photos you choose to select and process in the app.
* **Right to Opt-Out:** You can revoke camera or storage permissions at any time through your Android device's *Settings > Apps > Smart Corner AI > Permissions*.
* **Right to Deletion:** Since no data is permanently saved on our servers, clearing app storage or deleting local output files fulfills data erasure rights instantly.

---

## 10. Changes to This Privacy Policy

We may update this Privacy Policy from time to time to reflect changes in legal requirements, third-party API policies, or app updates. The updated version will be indicated by a revised "Effective Date" at the top of this policy. We encourage users to review this policy periodically.

---

## 11. Contact Us & Developer Information

If you have any questions, concerns, feedback, or data privacy requests regarding **Smart Corner AI** or this Privacy Policy, please contact the developer directly:

* **Developer Name:** Bhupen Gamit
* **Official Email:** shipu8347@gmail.com
* **App Name:** Smart Corner AI
* **Package Identifier:** `com.bgs.smartcorner`
* **Developer Location:** Gujarat, India

---
*This Privacy Policy is effective as of August 11, 2026, and satisfies all Google Play Store Console publication and Data Safety requirements.*
