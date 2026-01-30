# Finance Manager - Complete System Presentation Guide

> **A Smart SMS-Based Transaction Management System with Maker-Checker Workflow**

---

## 📚 Table of Contents

1. [System Overview](#system-overview)
2. [Architecture](#architecture)
3. [User Roles & Permissions](#user-roles--permissions)
4. [Core Features](#core-features)
5. [SMS Parser Engine - The Heart](#sms-parser-engine)
6. [Maker-Checker Workflow](#maker-checker-workflow)
7. [Regex Template System](#regex-template-system)
8. [API Routing](#api-routing)
9. [Frontend Flow](#frontend-flow)
10. [Database Schema](#database-schema)
11. [Security Features](#security-features)

---

## 🎯 System Overview

### What Problem Does It Solve?

**The Problem:**
- People receive transaction SMS from banks (debit, credit, bills)
- Manually tracking expenses from SMS is tedious and error-prone
- Different banks use different SMS formats
- No centralized way to manage and analyze financial transactions

**Our Solution:**
- **Automatically parse banking SMS** using intelligent regex patterns
- **Extract transaction details** (amount, merchant, date, balance)
- **Auto-categorize expenses** (food, transport, shopping, etc.)
- **Provide financial insights** (spending by category, balance trends)
- **Secure workflow** with maker-checker approval for sensitive operations

### Key Innovation: Smart Regex Engine

Instead of hardcoding parsing logic for each bank, we use **regex templates** that can:
- Match any bank's SMS format
- Extract data using **named capturing groups**
- Be created, tested, and approved through a workflow
- Handle new bank formats without code changes

---

## 🏗️ Architecture

### Tech Stack

```
┌─────────────────────────────────────────────┐
│            Frontend (React)                  │
│  • React 18 + TypeScript                    │
│  • Tailwind CSS (Styling)                   │
│  • React Router (Navigation)                │
│  • TanStack Query (Data fetching)           │
│  • Framer Motion (Animations)               │
└──────────────┬──────────────────────────────┘
               │ HTTP/REST (Axios)
               │ JWT Authentication
┌──────────────▼──────────────────────────────┐
│         Backend (Spring Boot)                │
│  • Java 17 + Spring Boot 3.2                │
│  • Spring Security + JWT                    │
│  • Spring Data JPA                          │
│  • H2 Database (Dev) / MySQL (Prod)         │
│  • Maven (Build Tool)                       │
└──────────────┬──────────────────────────────┘
               │ JPA/Hibernate
┌──────────────▼──────────────────────────────┐
│            Database (H2/MySQL)               │
│  • Users, Roles                             │
│  • RegexTemplates                           │
│  • Transactions                             │
│  • Submissions (Workflow)                   │
│  • RegexRequests                            │
└─────────────────────────────────────────────┘
```

### System Architecture Diagram

```mermaid
graph TB
    subgraph Client
        A[User Browser]
    end
    
    subgraph Frontend
        B[React App]
        C[Auth Context]
        D[API Service]
    end
    
    subgraph Backend
        E[Spring Boot API]
        F[JWT Filter]
        G[Controllers]
        H[Services]
        I[Repositories]
    end
    
    subgraph Database
        J[(H2/MySQL)]
    end
    
    A --> B
    B --> C
    B --> D
    D -->|JWT Token| E
    E --> F
    F --> G
    G --> H
    H --> I
    I --> J
```

---

## 👥 User Roles & Permissions

### Three Distinct Roles

| Role | Purpose | Key Actions |
|------|---------|-------------|
| **USER** | Personal finance management | • Parse SMS<br>• View transactions<br>• Request new templates<br>• Get financial summary |
| **MAKER** | Create & submit data | • Parse SMS (needs approval)<br>• Create regex templates<br>• Submit for approval<br>• View own submissions |
| **CHECKER** | Review & approve | • Review pending submissions<br>• Approve/Reject templates<br>• Approve/Reject transactions<br>• View review history |

### Role-Based Access Control Flow

```mermaid
graph LR
    A[User Login] --> B{Role?}
    B -->|USER| C[User Dashboard]
    B -->|MAKER| D[Maker Dashboard]
    B -->|CHECKER| E[Checker Dashboard]
    
    C --> C1[Parse SMS ✓]
    C --> C2[Auto-create Transaction ✓]
    C --> C3[Request Template ✓]
    
    D --> D1[Parse SMS]
    D --> D2[Submit for Approval]
    D --> D3[Create Template]
    
    E --> E1[Review Queue]
    E --> E2[Approve/Reject]
```

### Why Three Roles?

**USER Role:**
- For individual users managing personal finances
- No approval needed (faster workflow)
- Trusted to create their own transactions

**MAKER Role:**
- For organizations where data entry needs validation
- Creates submissions that require review
- Prevents errors by adding validation layer

**CHECKER Role:**
- For organizations requiring dual control
- Prevents fraud through separation of duties
- Ensures data quality before final commitment

---

## 🎨 Core Features

### 1. SMS Parsing (All Roles)

**How It Works:**
1. User provides SMS text and sender address
2. System finds matching regex template for that sender
3. Regex extracts fields using named groups: `(?<amount>\d+\.\d{2})`
4. System auto-categorizes transaction based on merchant
5. Transaction is created (USER: auto, MAKER: after approval)

**Example:**
```
SMS: "Rs.1500 debited from A/c XX1234 to ZOMATO on 10-Jan-26. Avl Bal: Rs.45000"
Sender: AD-HDFCBK

Extracted:
- amount: 1500
- accountId: XX1234
- merchant: ZOMATO
- date: 10-Jan-26
- balance: 45000

Category: FOOD_DELIVERY (auto-detected)
```

### 2. Regex Template Management

**Template Lifecycle:**
```mermaid
stateDiagram-v2
    [*] --> DRAFT: Maker creates
    DRAFT --> PENDING_APPROVAL: Maker submits
    PENDING_APPROVAL --> ACTIVE: Checker approves
    PENDING_APPROVAL --> DRAFT: Checker rejects
    ACTIVE --> DEPRECATED: Admin deprecates
    DEPRECATED --> [*]
```

### 3. Financial Analytics (USER Role)

**Dashboard Features:**
- Total Credits vs Debits
- Current Balance
- Category-wise Spending Breakdown
- Transaction Count
- Monthly Trends

### 4. Template Request System (Automatic)

**User Workflow:**
```
User encounters unknown bank SMS
      ↓
User tries to parse SMS
      ↓
System detects NO_TEMPLATE_FOUND
      ↓
System AUTOMATICALLY creates template request
      ↓
Request appears instantly in Maker Dashboard
      ↓
Maker creates template
      ↓
Checker approves template
      ↓
Template becomes ACTIVE
      ↓
User can now parse SMS from that bank
```

**Key Feature: Zero-Friction Requests**
- No manual button clicking required
- System auto-detects missing templates
- Auto-creates request with sample SMS
- Prevents duplicate requests (checks for existing pending requests)
- User sees informative message about auto-request
- User can track request status in "My Template Requests"

---

## 🧠 SMS Parser Engine - The Heart

### How the Parser Works

```mermaid
flowchart TD
    A[SMS + Sender] --> B{Find Active Templates}
    B -->|No Templates| C[Return: NO_TEMPLATE_FOUND]
    B -->|Templates Found| D[Try Each Template]
    D --> E{Regex Match?}
    E -->|Yes| F[Extract Fields]
    F --> G[Auto-Categorize]
    G --> H[Return: SUCCESS]
    E -->|No| I[Calculate Similarity]
    I --> J{High Similarity?}
    J -->|Yes 70-90%| K[Suggest: Minor Variation]
    J -->|Medium 50-70%| L[Suggest: Update Template]
    J -->|Low <50%| M[Suggest: Create New Template]
```

### Named Capturing Groups

**What They Are:**
```regex
(?<fieldName>pattern)
```

**Example:**
```regex
Rs\.(?<amount>\d+\.?\d*) (?<txnType>debited|credited) from A/c (?<accountId>\w+) to (?<merchant>[A-Z]+)
```

**Extracted Fields:**
```json
{
  "amount": "1500.00",
  "txnType": "debited",
  "accountId": "XX1234",
  "merchant": "ZOMATO"
}
```

### Standard Field Names (64 Fields)

The system enforces **standard field names** to ensure consistency:

| Category | Fields |
|----------|--------|
| **Transaction Core** | amount, txnType, txnDate, referenceNumber |
| **Account** | accountId, accountName, senderAccountId, receiverAccountId |
| **Balance** | balance, availableBalance, creditLimit, outstanding |
| **Bank & Party** | bankName, senderName, receiverName |
| **Merchant** | merchant, merchantName, vendor, merchantId |
| **Bills** | billId, billDate, dueDate, billPeriod |
| **Cards** | cardNumber |

**Why Standard Names?**
- Consistent data structure across all templates
- Easier to query and analyze transactions
- Frontend knows what fields to expect
- Reduces errors from typos or inconsistent naming

### Field Validation

```mermaid
flowchart LR
    A[Maker Creates Template] --> B[Extract Named Groups]
    B --> C{All Fields Standard?}
    C -->|Yes| D[Allow Template]
    C -->|No| E[Show Suggestions]
    E --> F[Maker Fixes Fields]
    F --> B
```

### Auto-Categorization

The system automatically categorizes transactions based on merchant name:

```java
// Categories: FOOD_DELIVERY, SHOPPING, TRANSPORT, UTILITIES, etc.

ZOMATO → FOOD_DELIVERY
AMAZON → SHOPPING
UBER → TRANSPORT
APOLLO → HEALTHCARE
NETFLIX → ENTERTAINMENT
```

**Algorithm:**
1. Extract merchant name from SMS
2. Check against predefined merchant list (case-insensitive)
3. Assign category
4. Store in transaction record

---

## 🔄 Maker-Checker Workflow

### Why Maker-Checker?

**Separation of Duties:**
- **Maker** creates/enters data but cannot approve it
- **Checker** reviews and approves but cannot create it
- **Prevents**: Fraud, errors, unauthorized changes
- **Ensures**: Data quality, accountability, audit trail

### Workflow Types

#### 1. Template Approval Workflow

```mermaid
sequenceDiagram
    participant M as Maker
    participant S as System
    participant C as Checker
    participant DB as Database

    M->>S: Create Template (DRAFT)
    S->>DB: Save Template
    M->>S: Submit for Approval
    S->>DB: Update Status: PENDING_APPROVAL
    S->>DB: Create Submission Record
    
    C->>S: View Pending Queue
    S->>C: Show Submission
    C->>S: Test Regex Against Sample
    
    alt Approve
        C->>S: Approve Submission
        S->>DB: Update Template: ACTIVE
        S->>DB: Update Submission: APPROVED
        Note over S,DB: Template can now be used
    else Reject
        C->>S: Reject (with reason)
        S->>DB: Update Template: DRAFT
        S->>DB: Update Submission: REJECTED
        Note over M: Maker sees rejection reason
    end
```

#### 2. Transaction Approval Workflow (MAKER only)

```mermaid
sequenceDiagram
    participant M as Maker
    participant S as System
    participant C as Checker
    participant DB as Database

    M->>S: Parse SMS
    S->>M: Return Extracted Fields
    M->>S: Submit Parsed SMS
    S->>DB: Create Submission (PENDING)
    
    C->>S: View Pending Queue
    S->>C: Show Submission
    C->>S: Review Data
    
    alt Approve
        C->>S: Approve
        S->>DB: Create Transaction
        S->>DB: Update Submission: APPROVED
        Note over M: Transaction created
    else Reject
        C->>S: Reject (with reason)
        S->>DB: Update Submission: REJECTED
        Note over M: Maker sees rejection reason
    end
```

### Auto-Approval Logic

**When SMS perfectly matches template:**
```java
if (matchStatus.equals("MATCHED")) {
    // Skip checker approval for perfect matches
    submission.setStatus(APPROVED);
    createTransaction(submission);
}
```

**Why Auto-Approve?**
- Perfect regex matches are reliable
- Reduces checker workload
- Speeds up workflow
- Still creates audit trail (submission record)

### Separation of Duties Rules

```mermaid
graph TB
    A[Submission Created by Maker X] --> B{Checker Y reviews}
    B -->|Y = X| C[❌ REJECTED<br>Cannot review own submission]
    B -->|Y ≠ X| D[✓ ALLOWED<br>Proceed with review]
```

**Enforced in Code:**
```java
if (submission.getSubmittedBy().getId().equals(checker.getId())) {
    throw new UnauthorizedActionException(
        "You cannot review your own submissions"
    );
}
```

---

## 📝 Regex Template System

### Template Structure

```java
RegexTemplate {
    id: Long
    bankName: String            // "HDFC Bank"
    senderAddress: String       // "AD-HDFCBK"
    templateType: TemplateType  // DEBIT, CREDIT, BILL_DUE
    regexPattern: String        // Regex with named groups
    fieldMappings: String       // Comma-separated field names
    sampleSms: String          // Example SMS for testing
    status: TemplateStatus      // DRAFT, PENDING_APPROVAL, ACTIVE
    createdBy: User
    approvedBy: User
}
```

### Template Types

| Type | Purpose | Example |
|------|---------|---------|
| `DEBIT` | Money debited from account | Card payment, ATM withdrawal |
| `CREDIT` | Money credited to account | Salary, refund, deposit |
| `CREDIT_UPI` | UPI credit received | UPI payment received |
| `DEBIT_UPI` | UPI debit sent | UPI payment sent |
| `BILL_DUE` | Bill payment due | Credit card bill |
| `ATM_WITHDRAWAL` | Cash withdrawn | ATM transaction |

### Creating a Template (Step-by-Step)

**Step 1: Maker provides basic info**
```json
{
  "bankName": "HDFC Bank",
  "senderAddress": "AD-HDFCBK",
  "templateType": "DEBIT",
  "sampleSms": "Rs.1500.00 debited from A/c XX1234..."
}
```

**Step 2: Maker writes regex pattern**
```regex
Rs\.(?<amount>\d+\.?\d*) (?<txnType>debited) from A/c (?<accountId>\w+) to (?<merchant>[A-Z]+) on (?<date>[\d-A-Za-z]+)\. Avl Bal: Rs\.(?<balance>\d+)
```

**Step 3: System validates field names**
```java
// Extracts: amount, txnType, accountId, merchant, date, balance
// Checks: All are standard field names ✓
```

**Step 4: Maker tests pattern**
```
Input: Sample SMS
Output: Extracted fields shown in preview
```

**Step 5: Maker submits for approval**
```
Status: DRAFT → PENDING_APPROVAL
Submission created in checker queue
```

**Step 6: Checker reviews**
```
Checker tests regex against sample SMS
Checker approves or rejects with reason
```

**Step 7: Template activated**
```
Status: PENDING_APPROVAL → ACTIVE
Template can now be used for parsing
```

### Field Name Suggestions

**If maker uses non-standard field names:**
```
Maker types: "amt" (invalid)
System suggests: "amount" (standard)

Maker types: "acc" (invalid)
System suggests: "accountId" or "accountName"
```

### Intelligent Parsing Failure Messages

When SMS fails to parse, system provides helpful guidance:

**High Similarity (70-90%):**
```
"⚠️ MINOR VARIATION DETECTED (85% similar)
The SMS format is very similar but has minor differences.
Suggested Action: Update existing template to handle this variation."
```

**Medium Similarity (50-70%):**
```
"⚡ MODERATE VARIATION DETECTED (65% similar)
The SMS format is somewhat different from existing templates.
Suggested Action: Create a new template variant for this format."
```

**Low Similarity (<50%):**
```
"🆕 NEW FORMAT DETECTED
This SMS format is significantly different.
Suggested Action: Create a completely new template."
```

---

## 🛤️ API Routing

### Backend API Structure

```
/api
├── /auth
│   ├── POST /login          # Authenticate user
│   └── POST /register       # Register new user
│
├── /user (USER role)
│   ├── POST /parse          # Parse SMS (auto-create transaction)
│   ├── POST /parse/bulk     # Bulk parse SMS
│   ├── POST /request-regex  # Request new template
│   ├── GET /my-regex-requests
│   ├── GET /transactions    # Get user transactions
│   ├── GET /summary         # Financial summary
│   └── GET /stats           # Transaction statistics
│
├── /maker (MAKER role)
│   ├── POST /parse-sms      # Parse SMS (no auto-create)
│   ├── POST /submit-parsed-sms # Submit for approval
│   ├── POST /create-template   # Create new template
│   ├── POST /test-regex     # Test regex pattern
│   ├── POST /submit-template/{id} # Submit for approval
│   ├── GET /my-submissions  # View own submissions
│   ├── GET /my-templates    # View own templates
│   ├── GET /active-templates
│   ├── GET /regex-requests  # User template requests
│   └── GET /field-names     # Standard field reference
│
└── /checker (CHECKER role)
    ├── GET /pending-queue   # View pending submissions
    ├── POST /review-submission/{id} # Approve/Reject
    ├── GET /review-history  # View review history
    └── GET /submission/{id} # Get submission details
```

### Request/Response Flow

```mermaid
sequenceDiagram
    participant F as Frontend
    participant JWT as JWT Filter
    participant C as Controller
    participant S as Service
    participant R as Repository
    participant DB as Database

    F->>JWT: HTTP Request + JWT Token
    JWT->>JWT: Validate Token
    JWT->>JWT: Extract User & Role
    JWT->>C: Authenticated Request
    
    C->>C: Check Role Permissions
    alt Authorized
        C->>S: Call Service Method
        S->>R: Query Data
        R->>DB: Execute SQL
        DB->>R: Return Results
        R->>S: Return Entities
        S->>S: Apply Business Logic
        S->>C: Return DTO
        C->>F: HTTP 200 OK + Data
    else Unauthorized
        C->>F: HTTP 403 Forbidden
    end
```

### JWT Authentication Flow

```mermaid
sequenceDiagram
    participant U as User
    participant F as Frontend
    participant A as Auth Controller
    participant J as JWT Util
    participant DB as Database

    U->>F: Enter Credentials
    F->>A: POST /auth/login {username, password}
    A->>DB: Find User
    alt User Exists & Password Correct
        A->>J: Generate Token(user, role)
        J->>A: JWT Token
        A->>F: {token, username, role}
        F->>F: Store Token in LocalStorage
        F->>U: Redirect to Dashboard
    else Invalid Credentials
        A->>F: HTTP 401 Unauthorized
        F->>U: Show Error
    end
    
    Note over F: For subsequent requests
    F->>A: Request + Authorization: Bearer <token>
    A->>J: Validate Token
    J->>A: User Details
    A->>F: Protected Resource
```

### Role-Based Endpoints

**Enforcement:**
```java
// In Controller
@PreAuthorize("hasRole('MAKER')")
@PostMapping("/create-template")
public ResponseEntity<RegexTemplateDTO> createTemplate(...) {
    // Only MAKER role can access
}

@PreAuthorize("hasRole('CHECKER')")
@GetMapping("/pending-queue")
public ResponseEntity<List<SubmissionDTO>> getPendingQueue() {
    // Only CHECKER role can access
}
```

---

## 🎨 Frontend Flow

### Component Structure

```
src/
├── components/
│   └── common/
│       ├── Layout.tsx        # Page layout with navbar
│       ├── Navbar.tsx        # Navigation bar
│       └── PrivateRoute.tsx  # Route protection
├── hooks/
│   ├── useAuth.tsx           # Authentication context
│   └── useTheme.tsx          # Dark/Light theme
├── pages/
│   ├── LoginPage.tsx         # Login & Register
│   ├── UserDashboard.tsx     # USER role dashboard
│   ├── MakerDashboard.tsx    # MAKER role dashboard
│   ├── CheckerDashboard.tsx  # CHECKER role dashboard
│   └── TransactionsPage.tsx  # Transaction history
├── services/
│   ├── api.ts               # Axios instance with JWT
│   ├── authService.ts       # Auth API calls
│   ├── makerService.ts      # Maker API calls
│   ├── checkerService.ts    # Checker API calls
│   ├── userService.ts       # User API calls
│   └── transactionService.ts
└── types/
    └── index.ts              # TypeScript types
```

### Page Navigation Flow

```mermaid
graph TD
    A[Login Page] -->|Login Success| B{Check Role}
    B -->|USER| C[User Dashboard]
    B -->|MAKER| D[Maker Dashboard]
    B -->|CHECKER| E[Checker Dashboard]
    
    C --> C1[Parse SMS]
    C --> C2[View Transactions]
    C --> C3[Financial Summary]
    C --> C4[Request Template]
    
    D --> D1[Parse SMS]
    D --> D2[Create Template]
    D --> D3[My Submissions]
    D --> D4[Template Requests]
    
    E --> E1[Pending Queue]
    E --> E2[Review Submission]
    E --> E3[Review History]
```

### State Management

**Authentication State:**
```typescript
const AuthContext = createContext({
  isAuthenticated: false,
  user: null,
  role: null,
  token: null,
  login: (username, password) => {},
  logout: () => {},
});
```

**Protected Routes:**
```typescript
<PrivateRoute requiredRole="MAKER">
  <MakerDashboard />
</PrivateRoute>
```

**How PrivateRoute Works:**
```typescript
// If not authenticated → redirect to login
// If wrong role → redirect to their dashboard
// If correct role → show component
```

### API Service Layer

**Axios Configuration:**
```typescript
const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

// Add JWT token to every request
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});
```

### UI Features

**Real-time Feedback:**
- Toast notifications (sonner library)
- Loading states
- Error handling
- Success confirmations

**Animations:**
- Page transitions (framer-motion)
- Smooth scrolling
- Hover effects
- Loading spinners

**Dark Mode:**
- System preference detection
- Manual toggle
- Persistent across sessions

---

## 💾 Database Schema

### Entity Relationship Diagram

```mermaid
erDiagram
    USER ||--o{ TRANSACTION : owns
    USER ||--o{ SUBMISSION : creates
    USER ||--o{ SUBMISSION : reviews
    USER ||--o{ REGEX_TEMPLATE : creates
    USER ||--o{ REGEX_TEMPLATE : approves
    USER ||--o{ REGEX_REQUEST : requests
    
    REGEX_TEMPLATE ||--o{ TRANSACTION : uses
    REGEX_TEMPLATE ||--o{ SUBMISSION : references
    SUBMISSION ||--o| TRANSACTION : creates
    
    USER {
        Long id PK
        String username UK
        String email UK
        String password
        UserRole role
        DateTime createdAt
    }
    
    REGEX_TEMPLATE {
        Long id PK
        String bankName
        String senderAddress
        TemplateType templateType
        String regexPattern
        String fieldMappings
        String sampleSms
        TemplateStatus status
        Long createdBy FK
        Long approvedBy FK
        DateTime createdAt
        DateTime approvedAt
    }
    
    TRANSACTION {
        Long id PK
        Long userId FK
        Long submissionId FK
        Long templateId FK
        TransactionType transactionType
        TransactionCategory category
        BigDecimal amount
        BigDecimal balance
        String currency
        String accountId
        LocalDate transactionDate
        String merchantName
        String referenceNumber
        String paymentMode
        String bankName
        String rawSms
        DateTime createdAt
    }
    
    SUBMISSION {
        Long id PK
        SubmissionType submissionType
        Long templateId FK
        String rawSms
        String senderAddress
        String parsedData
        String matchedRegex
        String bankName
        SubmissionStatus status
        String rejectionReason
        Long submittedBy FK
        Long reviewedBy FK
        DateTime submittedAt
        DateTime reviewedAt
    }
    
    REGEX_REQUEST {
        Long id PK
        String senderAddress
        String sampleSms
        String bankName
        String notes
        RequestStatus status
        Long requestedBy FK
        Long fulfilledBy FK
        DateTime requestedAt
        DateTime fulfilledAt
    }
```

### Key Tables Explained

**1. USER Table**
- Stores user credentials and roles
- Passwords hashed with BCrypt
- Created timestamp for audit

**2. REGEX_TEMPLATE Table**
- Core of SMS parsing system
- Stores regex patterns and field mappings
- Tracks creator and approver for accountability
- Status controls when template can be used

**3. TRANSACTION Table**
- Financial transaction records
- Links to user, submission, and template
- Auto-categorized based on merchant
- Stores balance snapshots

**4. SUBMISSION Table**
- Maker-checker workflow records
- Can be for templates or parsed SMS
- Stores parsed data as JSON string
- Tracks reviewer and timestamp

**5. REGEX_REQUEST Table**
- User requests for new templates
- Connects users with makers
- Tracks fulfillment status

---

## 🔒 Security Features

### 1. JWT Authentication

**Token Structure:**
```json
{
  "sub": "john_doe",           // Username
  "role": "MAKER",             // User role
  "iat": 1706544000,           // Issued at
  "exp": 1706630400            // Expiry (24 hours)
}
```

**Security:**
- Token signed with secret key
- Cannot be tampered without detection
- Auto-expires after 24 hours
- Stored in localStorage (frontend)

### 2. Password Security

**BCrypt Hashing:**
```java
// Registration
String hashedPassword = passwordEncoder.encode(plainPassword);
user.setPassword(hashedPassword);

// Login
if (passwordEncoder.matches(plainPassword, user.getPassword())) {
    // Password correct
}
```

**Why BCrypt?**
- Industry-standard algorithm
- Includes salt automatically
- Computationally expensive (prevents brute force)
- Adaptive (can increase cost factor over time)

### 3. Role-Based Access Control

**Method-Level Security:**
```java
@PreAuthorize("hasRole('MAKER')")
public ResponseEntity<?> createTemplate(...) {
    // Only MAKER role allowed
}
```

**Database-Level Security:**
```java
// Users can only see their own transactions
transactionRepository.findByUser(currentUser);
```

### 4. Separation of Duties

**Enforced Rules:**
- ✓ Makers cannot approve their own submissions
- ✓ Checkers cannot create submissions
- ✓ Users cannot see other users' transactions
- ✓ Only ACTIVE templates can be used

### 5. Input Validation

**Backend Validation:**
```java
@Valid @NotNull
private String rawSms;

@Pattern(regexp = "^[A-Z]{2}-[A-Z0-9]+$")
private String senderAddress;
```

**Frontend Validation:**
- Required field checks
- Format validation
- Length limits
- Regex pattern testing

### 6. SQL Injection Prevention

**JPA/Hibernate:**
```java
// Parameterized queries prevent injection
@Query("SELECT t FROM Transaction t WHERE t.user = :user")
List<Transaction> findByUser(@Param("user") User user);
```

### 7. Cross-Origin Resource Sharing (CORS)

**Configuration:**
```java
@CrossOrigin(origins = {
    "http://localhost:5173",  // Vite dev server
    "http://localhost:3000"   // Alternative
})
```

---

## 📊 Complete User Workflows

### Workflow 1: USER Parsing SMS

```mermaid
flowchart TD
    A[USER logs in] --> B[Navigate to Dashboard]
    B --> C[Enter SMS + Sender]
    C --> D[Click 'Parse SMS']
    D --> E{Template Exists?}
    E -->|No| F[Show 'Request Template' option]
    F --> G[USER submits template request]
    G --> H[Request appears in Maker Dashboard]
    E -->|Yes| I[Parse SMS with regex]
    I --> J{Match Found?}
    J -->|Yes| K[Extract Fields]
    K --> L[Auto-Categorize]
    L --> M[Create Transaction Immediately]
    M --> N[Show Success + Transaction Details]
    J -->|No| O[Show Failure + Suggestions]
```

### Workflow 2: MAKER Creating Template

```mermaid
flowchart TD
    A[MAKER logs in] --> B[Navigate to Dashboard]
    B --> C[See Template Requests from Users]
    C --> D[Click 'Create New Template']
    D --> E[Fill Template Details]
    E --> F[Write Regex Pattern]
    F --> G[System Validates Field Names]
    G --> H{All Fields Standard?}
    H -->|No| I[Show Suggestions]
    I --> F
    H -->|Yes| J[Test Pattern with Sample SMS]
    J --> K{Pattern Works?}
    K -->|No| L[Adjust Pattern]
    L --> J
    K -->|Yes| M[Save as DRAFT]
    M --> N[Submit for Approval]
    N --> O[Status: PENDING_APPROVAL]
    O --> P[Submission in Checker Queue]
```

### Workflow 3: CHECKER Approving Template

```mermaid
flowchart TD
    A[CHECKER logs in] --> B[Navigate to Pending Queue]
    B --> C[See List of Submissions]
    C --> D[Click on Template Submission]
    D --> E[View Template Details]
    E --> F[Test Regex Against Sample SMS]
    F --> G[Review Extracted Fields]
    G --> H{Approve or Reject?}
    H -->|Approve| I[Click 'Approve']
    I --> J[Template Status: ACTIVE]
    J --> K[User Regex Requests: FULFILLED]
    K --> L[Template Available for Parsing]
    H -->|Reject| M[Enter Rejection Reason]
    M --> N[Click 'Reject']
    N --> O[Template Status: DRAFT]
    O --> P[Maker Sees Rejection Reason]
```

### Workflow 4: MAKER Submitting Parsed SMS

```mermaid
flowchart TD
    A[MAKER logs in] --> B[Navigate to Dashboard]
    B --> C[Enter SMS + Sender]
    C --> D[Click 'Parse SMS']
    D --> E{Template Exists?}
    E -->|No| F[Cannot Parse]
    E -->|Yes| G[Parse SMS]
    G --> H{Perfect Match?}
    H -->|Yes| I[Auto-Approve]
    I --> J[Transaction Created Immediately]
    H -->|No| K[Manual Review Required]
    K --> L[Click 'Submit for Approval']
    L --> M[Submission in Checker Queue]
    M --> N[CHECKER Reviews]
    N --> O{Approve or Reject?}
    O -->|Approve| J
    O -->|Reject| P[Maker Sees Rejection Reason]
```

---

## 🎬 Presentation Tips

### 1. Start with Problem Statement

**Say:**
> "Imagine you receive 10-15 banking SMS every day. Manually tracking all these transactions is tedious and error-prone. Our system automatically parses these SMS, extracts transaction details, and provides financial insights."

### 2. Highlight Key Innovation

**Say:**
> "Instead of hardcoding parsing logic for each bank, we created a smart regex template system. Makers create templates with named capturing groups, checkers approve them, and users can instantly parse SMS from any bank."

### 3. Explain Maker-Checker Value

**Say:**
> "In financial systems, a single mistake can cost thousands. Our maker-checker workflow ensures that no one person can both create and approve data. This separation of duties prevents fraud and ensures data quality."

### 4. Demo the System

**Show:**
1. **USER Workflow:** Parse SMS → Auto-create transaction → Show financial summary
2. **Template Creation:** MAKER creates template → CHECKER approves → Template becomes active
3. **Request Cycle:** USER requests template → MAKER creates → CHECKER approves → USER can parse

### 5. Technical Highlights

**Emphasize:**
- RESTful API architecture
- JWT-based authentication
- JPA for database operations
- React with TypeScript for type safety
- Responsive dark mode design

### 6. Security Features

**Say:**
> "Security is paramount in financial applications. We use BCrypt password hashing, JWT tokens with expiration, role-based access control at both API and database levels, and enforce separation of duties through code."

### 7. Scalability Points

**Say:**
> "The regex template system makes our solution infinitely scalable. When a new bank format appears, we don't need to change code—just create a new template. The system can handle any bank's SMS format worldwide."

---

## 📈 Future Enhancements

1. **Machine Learning Integration**
   - Train ML model on historical SMS
   - Auto-generate regex patterns
   - Predict transaction categories

2. **Mobile App**
   - Direct SMS access (Android)
   - Push notifications
   - Offline mode

3. **Advanced Analytics**
   - Spending forecasts
   - Budget alerts
   - Investment recommendations

4. **Multi-Bank Integration**
   - Direct bank API integration
   - Real-time balance updates
   - Automated reconciliation

5. **Export Features**
   - PDF statements
   - Excel exports
   - Tax report generation

---

## 🎯 Key Takeaways for Presentation

1. **Problem**: Manual transaction tracking is tedious
2. **Solution**: Automated SMS parsing with regex templates
3. **Innovation**: Template system that works for any bank
4. **Security**: Maker-checker workflow ensures data integrity
5. **Scalability**: No code changes needed for new banks
6. **Technology**: Modern stack (Spring Boot + React + JWT)
7. **User Experience**: Role-based dashboards with intuitive UI

---

## 📚 Glossary

- **Regex**: Regular Expression - Pattern matching language
- **Named Capturing Group**: `(?<name>pattern)` - Extracts and names matched text
- **JWT**: JSON Web Token - Secure authentication token
- **BCrypt**: Password hashing algorithm
- **DTO**: Data Transfer Object - Object for API responses
- **JPA**: Java Persistence API - Database abstraction
- **Maker-Checker**: Two-person approval workflow
- **CRUD**: Create, Read, Update, Delete operations
- **REST**: Representational State Transfer - API architecture

---

## 🎓 Conclusion

This Finance Manager system demonstrates:
- **Full-stack development** (React + Spring Boot)
- **Security best practices** (JWT, BCrypt, RBAC)
- **Design patterns** (MVC, DTO, Service Layer)
- **Workflow automation** (Maker-Checker)
- **Smart algorithms** (Regex parsing, auto-categorization)
- **Modern UI/UX** (Responsive, dark mode, animations)

It solves a real-world problem with an elegant, scalable solution.

---

**Created by**: Ayush Kumar  
**Project**: Finance Manager - SMS Transaction Management System  
**Tech Stack**: Spring Boot 3.2, React 18, TypeScript, H2/MySQL  
**Date**: January 2026
