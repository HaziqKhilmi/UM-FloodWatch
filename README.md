# UM-FloodWatch
# UM FloodWatch (`umflooddesign`)

**UM FloodWatch** is a native Android application for centralised campus flood reporting, real-time map monitoring, and verified hazard alerting for the Universiti Malaya (UM) community. Built to align with **SDG 13 (Climate Action — Target 13.1)**, it helps students, staff, and campus administrators share, verify, and respond to temporary flooding incidents around campus.

> **Important Design Principle:** AI image assessment is strictly **decision support only**. The model does not autonomously verify incidents, publish alerts, or measure actual water depth. An authorised administrator makes the final verification and severity decision.

---

## Key Features (MVP)
- **Authentication & Role-Based Access:** Secure sign-up and login with separate flows for Regular Users (students, lecturers, staff) and Administrators.
- **Flood Incident Reporting:** Submit reports with a written description, photo evidence, location landmark/coordinates, and user-selected severity (`Low`, `Moderate`, `Severe`).
- **AI-Assisted Severity Estimation:** Lightweight image classification providing a visible severity estimate (`No visible flooding`, `Low`, `Moderate`, `Severe`) and confidence score for admin review.
- **Interactive Campus Flood Map:** Google Maps view centered on Universiti Malaya with colour- and text-labeled markers for `Pending`, `Verified`, and `Resolved` incidents.
- **Admin Review & Audit Trail:** Dedicated admin dashboard to inspect evidence, override severity, approve/reject/resolve reports, and log all status changes in `incidentLogs`.
- **Verified Flood Alerts:** Push notifications via Firebase Cloud Messaging (FCM) triggered when an admin verifies an incident, plus an in-app notification history.

---

## Tech Stack
- **Mobile App:** Android (Min SDK 26, Target SDK 34), Java, XML, Material Design
- **Backend & Database:** Firebase Authentication, Cloud Firestore, Firebase Storage, Cloud Functions, Firebase Cloud Messaging (FCM)
- **Mapping & Location:** Google Maps SDK for Android, FusedLocationProviderClient
- **AI Component:** TensorFlow Lite (`.tflite`) image classifier (or clearly labeled prototype)

### Design System
| Element | Value |
| :--- | :--- |
| Primary Colour | Navy `#123B63` |
| Secondary Blue | `#2878B5` |
| Warning | Amber `#F59E0B` |
| Danger | Red `#DC2626` |
| Typography | Roboto |

---

## Firestore Data Structure
- `users` — User profiles and roles (`resident` | `admin`)
- `floodReports` — Incident reports, photo URLs, coordinates, user/AI/admin severities, and status
- `notifications` — Broadcasted alert records for verified incidents
- `aiAssessments` — Model predictions, confidence scores, and model identifiers
- `incidentLogs` — Audit logs tracking admin status transitions

---

## Team & Branch Allocation
| Member | Role | Branch | Scope |
| :--- | :--- | :--- | :--- |
| **Member 1** | Project Lead, Auth & Core Navigation | `auth-and-core` | Splash, Auth, Resident Dashboard, BottomNav, repo management |
| **Member 2** | Database & Backend Engineer | `firebase-backend` | Firestore schema, Security Rules, Storage rules, Cloud Functions/FCM |
| **Member 3** | Frontend — Reporting & Media Upload | `flood-reporting` | Report Flood form, image compression/upload, AI preview card |
| **Member 4** | Frontend — Mapping & Incident Details | `flood-map-alerts` | Google Maps SDK, markers, Incident Details, Notification History |
| **Member 5** | Admin Panel, AI Classifier & QA Lead | `admin-and-ai` | Admin Dashboard/Review, TFLite classifier, `incidentLogs`, TC01–TC08 |

---

## Getting Started

1. **Clone the repository**
   ```bash
   git clone <your-repo-url>
   cd umflooddesign
