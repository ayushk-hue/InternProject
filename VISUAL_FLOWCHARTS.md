# Finance Manager - Visual Flowcharts & Diagrams

> **Visual representations for presentation slides**

---

## 🎨 System Architecture - High Level

```mermaid
graph TB
    subgraph "👤 Users"
        U1[USER<br/>Personal Finance]
        U2[MAKER<br/>Data Entry]
        U3[CHECKER<br/>Data Approval]
    end
    
    subgraph "🎨 Frontend Layer"
        R[React App<br/>TypeScript + Tailwind]
        A[Authentication<br/>JWT Tokens]
        D[Dashboards<br/>Role-Based UI]
    end
    
    subgraph "⚙️ Backend Layer"
        API[REST API<br/>Spring Boot]
        SEC[Security<br/>JWT + RBAC]
        SVC[Business Logic<br/>Services]
        PAR[SMS Parser<br/>Regex Engine]
    end
    
    subgraph "💾 Data Layer"
        DB[(Database<br/>H2/MySQL)]
        ENT[Entities<br/>JPA/Hibernate]
    end
    
    U1 --> R
    U2 --> R
    U3 --> R
    R --> A
    A --> API
    R --> D
    D --> API
    API --> SEC
    SEC --> SVC
    SVC --> PAR
    SVC --> ENT
    ENT --> DB
    
    style U1 fill:#4CAF50,color:#fff
    style U2 fill:#2196F3,color:#fff
    style U3 fill:#FF9800,color:#fff
    style PAR fill:#E91E63,color:#fff
    style DB fill:#9C27B0,color:#fff
```

---

## 🔄 Complete System Data Flow

```mermaid
flowchart LR
    subgraph Input
        SMS[📱 Banking SMS]
        USER[👤 User]
    end
    
    subgraph Processing
        PARSE[🔍 Parse SMS<br/>Regex Matching]
        EXTRACT[📤 Extract Fields<br/>Named Groups]
        CATEGORIZE[🏷️ Auto-Categorize<br/>Merchant Detection]
        WORKFLOW{🔄 Workflow?}
    end
    
    subgraph Storage
        TXN[(💰 Transaction<br/>Database)]
        SUB[(📋 Submission<br/>Pending Queue)]
    end
    
    subgraph Output
        DASH[📊 Dashboard<br/>Analytics]
        INSIGHTS[💡 Insights<br/>Spending Patterns]
    end
    
    SMS --> USER
    USER --> PARSE
    PARSE --> EXTRACT
    EXTRACT --> CATEGORIZE
    CATEGORIZE --> WORKFLOW
    WORKFLOW -->|USER Role<br/>Auto-Create| TXN
    WORKFLOW -->|MAKER Role<br/>Manual Review| SUB
    SUB -->|Approved| TXN
    TXN --> DASH
    DASH --> INSIGHTS
    INSIGHTS --> USER
    
    style PARSE fill:#E91E63,color:#fff
    style TXN fill:#4CAF50,color:#fff
    style SUB fill:#FF9800,color:#fff
    style INSIGHTS fill:#9C27B0,color:#fff
```

---

## 👥 Role-Based Feature Access

```mermaid
graph TB
    subgraph "🎭 Roles"
        USER[👤 USER<br/>Personal Finance]
        MAKER[👨‍💼 MAKER<br/>Data Entry]
        CHECKER[✅ CHECKER<br/>Approver]
    end
    
    subgraph "✨ Features"
        F1[Parse SMS]
        F2[View Transactions]
        F3[Financial Summary]
        F4[Request Templates]
        F5[Create Templates]
        F6[Submit for Approval]
        F7[Review Queue]
        F8[Approve/Reject]
    end
    
    USER -->|✓ Auto-Create| F1
    USER -->|✓| F2
    USER -->|✓| F3
    USER -->|✓| F4
    
    MAKER -->|✓ Manual Review| F1
    MAKER -->|✓| F2
    MAKER -->|✓| F5
    MAKER -->|✓| F6
    
    CHECKER -->|✓| F7
    CHECKER -->|✓| F8
    
    style USER fill:#4CAF50,color:#fff
    style MAKER fill:#2196F3,color:#fff
    style CHECKER fill:#FF9800,color:#fff
```

---

## 🧠 SMS Parser Engine - Detailed Flow

```mermaid
flowchart TD
    START([📱 SMS + Sender Address]) --> VALIDATE{Valid Input?}
    VALIDATE -->|No| ERR1[❌ Return Error:<br/>'Invalid Input']
    VALIDATE -->|Yes| FIND[🔍 Find Active Templates<br/>for Sender]
    
    FIND --> CHECK{Templates<br/>Found?}
    CHECK -->|No| ERR2[❌ Return:<br/>'NO_TEMPLATE_FOUND'<br/>Suggest: Create Template]
    
    CHECK -->|Yes| LOOP[📋 Loop Through<br/>Each Template]
    LOOP --> MATCH{Regex<br/>Match?}
    
    MATCH -->|Yes| EXTRACT[✅ Extract Fields<br/>Using Named Groups]
    EXTRACT --> CATEGORY[🏷️ Auto-Categorize<br/>Based on Merchant]
    CATEGORY --> SUCCESS[✅ Return:<br/>'MATCHED'<br/>+ Extracted Fields]
    
    MATCH -->|No| SIMILARITY[📊 Calculate Similarity<br/>with Sample SMS]
    SIMILARITY --> MORE{More<br/>Templates?}
    MORE -->|Yes| LOOP
    MORE -->|No| ANALYZE[🔬 Analyze Best Similarity]
    
    ANALYZE --> LEVEL{Similarity<br/>Level?}
    LEVEL -->|70-90%| MINOR[⚠️ Minor Variation<br/>Suggest: Update Template]
    LEVEL -->|50-70%| MODERATE[⚡ Moderate Variation<br/>Suggest: Create Variant]
    LEVEL -->|<50%| NEW[🆕 New Format<br/>Suggest: Create New Template]
    
    MINOR --> FAIL[❌ Return:<br/>'PARSE_FAILED'<br/>+ Suggestions]
    MODERATE --> FAIL
    NEW --> FAIL
    
    style START fill:#4CAF50,color:#fff
    style SUCCESS fill:#4CAF50,color:#fff
    style ERR1 fill:#F44336,color:#fff
    style ERR2 fill:#F44336,color:#fff
    style FAIL fill:#FF9800,color:#fff
    style EXTRACT fill:#E91E63,color:#fff
```

---

## 📝 Regex Template Lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT: Maker Creates<br/>🎨 Design Phase
    
    DRAFT --> PENDING: Maker Submits<br/>📤 Submit for Review
    
    PENDING --> ACTIVE: Checker Approves<br/>✅ Goes Live
    PENDING --> DRAFT: Checker Rejects<br/>❌ Needs Fixes
    
    ACTIVE --> DEPRECATED: Admin Deprecates<br/>⏸️ Stop Using
    
    DEPRECATED --> [*]: Archive<br/>🗄️ Keep for Audit
    
    note right of DRAFT
        • Maker designs regex
        • Tests with samples
        • Validates field names
    end note
    
    note right of PENDING
        • In checker queue
        • Awaiting approval
        • Cannot be used yet
    end note
    
    note right of ACTIVE
        • Available for parsing
        • Users can use it
        • Audited and approved
    end note
```

---

## 🔐 Authentication & Authorization Flow

```mermaid
sequenceDiagram
    actor User
    participant Frontend
    participant API
    participant Auth
    participant JWT
    participant DB
    
    User->>Frontend: Enter Credentials
    Frontend->>API: POST /auth/login
    API->>Auth: Validate Credentials
    Auth->>DB: Find User
    DB->>Auth: User Data
    
    alt Valid Credentials
        Auth->>Auth: Verify Password<br/>(BCrypt)
        Auth->>JWT: Generate Token
        JWT->>Auth: JWT String
        Auth->>API: {token, role, username}
        API->>Frontend: 200 OK + Token
        Frontend->>Frontend: Store Token<br/>(LocalStorage)
        Frontend->>User: Redirect to Dashboard
    else Invalid Credentials
        Auth->>API: Invalid
        API->>Frontend: 401 Unauthorized
        Frontend->>User: Show Error
    end
    
    Note over Frontend,DB: Subsequent Requests
    
    User->>Frontend: Access Protected Resource
    Frontend->>API: Request + Bearer Token
    API->>JWT: Validate Token
    
    alt Valid Token
        JWT->>API: User + Role
        API->>API: Check Permissions
        API->>Frontend: Resource Data
        Frontend->>User: Display Data
    else Invalid Token
        JWT->>API: Invalid
        API->>Frontend: 403 Forbidden
        Frontend->>User: Redirect to Login
    end
```

---

## 🔄 Maker-Checker Workflow - Template Creation

```mermaid
flowchart TD
    subgraph "🎨 MAKER Phase"
        M1[📝 Create Template] --> M2[✍️ Write Regex Pattern]
        M2 --> M3[🧪 Test Pattern]
        M3 --> M4{Pattern<br/>Works?}
        M4 -->|No| M2
        M4 -->|Yes| M5[💾 Save as DRAFT]
        M5 --> M6[📤 Submit for Approval]
    end
    
    subgraph "⏳ Pending Queue"
        Q1[📋 Submission<br/>Status: PENDING]
    end
    
    subgraph "✅ CHECKER Phase"
        C1[👀 View Submission] --> C2[📖 Read Template Details]
        C2 --> C3[🧪 Test Regex]
        C3 --> C4[📊 Review Results]
        C4 --> C5{Decision}
    end
    
    subgraph "🎯 Outcomes"
        O1[✅ APPROVED<br/>Status: ACTIVE<br/>Template Live]
        O2[❌ REJECTED<br/>Status: DRAFT<br/>Needs Fixes]
    end
    
    M6 --> Q1
    Q1 --> C1
    C5 -->|Approve| O1
    C5 -->|Reject| O2
    O2 -.->|Maker Fixes| M2
    
    style M1 fill:#2196F3,color:#fff
    style Q1 fill:#FF9800,color:#fff
    style C1 fill:#FF9800,color:#fff
    style O1 fill:#4CAF50,color:#fff
    style O2 fill:#F44336,color:#fff
```

---

## 🔄 Maker-Checker Workflow - Parsed SMS

```mermaid
flowchart TD
    subgraph "👨‍💼 MAKER Actions"
        M1[📱 Receive SMS] --> M2[🔍 Parse SMS]
        M2 --> M3{Match<br/>Quality}
    end
    
    subgraph "🤖 Auto-Approval"
        A1[✅ Perfect Match<br/>100% Confidence] --> A2[💰 Create Transaction<br/>Immediately]
    end
    
    subgraph "👤 Manual Review"
        R1[⚠️ Partial Match<br/>Needs Review] --> R2[📤 Submit to Checker]
        R2 --> R3[📋 Pending Queue]
    end
    
    subgraph "✅ CHECKER Review"
        C1[👀 View Submission] --> C2[📊 Verify Data]
        C2 --> C3{Decision}
    end
    
    subgraph "🎯 Results"
        O1[✅ APPROVED<br/>Transaction Created]
        O2[❌ REJECTED<br/>Reason Provided]
    end
    
    M3 -->|Perfect| A1
    M3 -->|Partial| R1
    R3 --> C1
    C3 -->|Approve| O1
    C3 -->|Reject| O2
    
    style A1 fill:#4CAF50,color:#fff
    style R1 fill:#FF9800,color:#fff
    style O1 fill:#4CAF50,color:#fff
    style O2 fill:#F44336,color:#fff
```

---

## 🔄 User Template Request Flow (AUTOMATIC)

```mermaid
flowchart LR
    subgraph "👤 USER"
        U1[📱 Receives SMS<br/>from New Bank]
        U2[🔍 Tries to<br/>Parse SMS]
        U3[❌ No Template<br/>Found]
        U4[⚡ AUTO-REQUEST<br/>Created by System]
    end
    
    subgraph "👨‍💼 MAKER"
        M1[📩 See Request<br/>in Dashboard]
        M2[🎨 Create<br/>Template]
        M3[📤 Submit for<br/>Approval]
    end
    
    subgraph "✅ CHECKER"
        C1[👀 Review<br/>Template]
        C2[✅ Approve<br/>Template]
    end
    
    subgraph "🎯 Result"
        R1[🎉 Template<br/>ACTIVE]
        R2[✅ User Can<br/>Parse SMS]
    end
    
    U1 --> U2
    U2 --> U3
    U3 -->|System Auto-Creates| U4
    U4 -->|Instant Notification| M1
    M1 --> M2
    M2 --> M3
    M3 --> C1
    C1 --> C2
    C2 --> R1
    R1 --> R2
    R2 -.->|Feedback Loop| U1
    
    style U4 fill:#4CAF50,color:#fff
    style M2 fill:#2196F3,color:#fff
    style C2 fill:#FF9800,color:#fff
    style R1 fill:#9C27B0,color:#fff
    
    Note1[⚡ NO MANUAL ACTION NEEDED!<br/>System automatically creates request]
    style Note1 fill:#FFD700,color:#000
```

---

## 🏗️ Named Capturing Groups Explained

```mermaid
graph TB
    subgraph "📱 Sample SMS"
        SMS["Rs.1500.00 debited from A/c XX1234<br/>to ZOMATO on 10-Jan-26.<br/>Avl Bal: Rs.45000"]
    end
    
    subgraph "🔍 Regex Pattern"
        REGEX["Rs\.(?<amount>\d+\.?\d*)<br/>(?<txnType>debited)<br/>from A/c (?<accountId>\w+)<br/>to (?<merchant>[A-Z]+)<br/>on (?<date>[\d-A-Za-z]+)\.<br/>Avl Bal: Rs\.(?<balance>\d+)"]
    end
    
    subgraph "📤 Extracted Fields"
        F1[amount: 1500.00]
        F2[txnType: debited]
        F3[accountId: XX1234]
        F4[merchant: ZOMATO]
        F5[date: 10-Jan-26]
        F6[balance: 45000]
    end
    
    subgraph "💰 Transaction"
        TXN[Amount: 1500<br/>Type: DEBIT<br/>Merchant: ZOMATO<br/>Category: FOOD_DELIVERY<br/>Date: 2026-01-10<br/>Balance: 45000]
    end
    
    SMS --> REGEX
    REGEX --> F1
    REGEX --> F2
    REGEX --> F3
    REGEX --> F4
    REGEX --> F5
    REGEX --> F6
    
    F1 --> TXN
    F2 --> TXN
    F3 --> TXN
    F4 --> TXN
    F5 --> TXN
    F6 --> TXN
    
    style SMS fill:#E3F2FD
    style REGEX fill:#E91E63,color:#fff
    style TXN fill:#4CAF50,color:#fff
```

---

## 🏷️ Auto-Categorization Logic

```mermaid
flowchart TD
    START[📱 Transaction SMS] --> PARSE[🔍 Parse SMS]
    PARSE --> EXTRACT[📤 Extract Merchant Name]
    
    EXTRACT --> MATCH{Match<br/>Merchant?}
    
    MATCH -->|ZOMATO, SWIGGY| CAT1[🍔 FOOD_DELIVERY]
    MATCH -->|AMAZON, FLIPKART| CAT2[🛒 SHOPPING]
    MATCH -->|UBER, OLA| CAT3[🚗 TRANSPORT]
    MATCH -->|APOLLO, MAX| CAT4[🏥 HEALTHCARE]
    MATCH -->|NETFLIX, HOTSTAR| CAT5[🎬 ENTERTAINMENT]
    MATCH -->|SHELL, BHARAT GAS| CAT6[⛽ FUEL]
    MATCH -->|DMart, RELIANCE| CAT7[🛍️ GROCERIES]
    MATCH -->|PVR, INOX| CAT8[🎪 ENTERTAINMENT]
    MATCH -->|IIT, COURSERA| CAT9[📚 EDUCATION]
    MATCH -->|No Match| CAT10[❓ OTHERS]
    
    CAT1 --> SAVE[💾 Save Category<br/>in Transaction]
    CAT2 --> SAVE
    CAT3 --> SAVE
    CAT4 --> SAVE
    CAT5 --> SAVE
    CAT6 --> SAVE
    CAT7 --> SAVE
    CAT8 --> SAVE
    CAT9 --> SAVE
    CAT10 --> SAVE
    
    SAVE --> ANALYTICS[📊 Use in Analytics]
    
    style START fill:#E3F2FD
    style EXTRACT fill:#E91E63,color:#fff
    style SAVE fill:#4CAF50,color:#fff
```

---

## 📊 Database Entity Relationships

```mermaid
erDiagram
    USER ||--o{ TRANSACTION : "owns"
    USER ||--o{ SUBMISSION : "creates"
    USER ||--o{ SUBMISSION : "reviews"
    USER ||--o{ REGEX_TEMPLATE : "creates"
    USER ||--o{ REGEX_TEMPLATE : "approves"
    USER ||--o{ REGEX_REQUEST : "requests"
    
    REGEX_TEMPLATE ||--o{ TRANSACTION : "uses"
    REGEX_TEMPLATE ||--o{ SUBMISSION : "references"
    SUBMISSION ||--o| TRANSACTION : "creates"
    
    USER {
        Long id PK
        String username UK
        String email UK
        String password
        UserRole role
    }
    
    REGEX_TEMPLATE {
        Long id PK
        String bankName
        String senderAddress
        String regexPattern
        String fieldMappings
        TemplateStatus status
        Long createdBy FK
        Long approvedBy FK
    }
    
    TRANSACTION {
        Long id PK
        Long userId FK
        TransactionType type
        TransactionCategory category
        BigDecimal amount
        BigDecimal balance
        String merchantName
        LocalDate txnDate
    }
    
    SUBMISSION {
        Long id PK
        SubmissionType type
        Long templateId FK
        String parsedData
        SubmissionStatus status
        Long submittedBy FK
        Long reviewedBy FK
    }
    
    REGEX_REQUEST {
        Long id PK
        String senderAddress
        String sampleSms
        RequestStatus status
        Long requestedBy FK
        Long fulfilledBy FK
    }
```

---

## 🛣️ Frontend Routing Structure

```mermaid
graph TB
    ROOT[/ Root Path] --> AUTH{Authenticated?}
    
    AUTH -->|No| LOGIN[/login<br/>Login Page]
    AUTH -->|Yes| ROLE{User Role?}
    
    ROLE -->|USER| USER_DASH[/user<br/>User Dashboard]
    ROLE -->|MAKER| MAKER_DASH[/maker<br/>Maker Dashboard]
    ROLE -->|CHECKER| CHECKER_DASH[/checker<br/>Checker Dashboard]
    
    USER_DASH --> TXN[/transactions<br/>Transaction List]
    
    subgraph "USER Features"
        USER_DASH
        TXN
        U1[Parse SMS]
        U2[Financial Summary]
        U3[Request Template]
    end
    
    subgraph "MAKER Features"
        MAKER_DASH
        M1[Parse SMS]
        M2[Create Template]
        M3[My Submissions]
        M4[Template Requests]
    end
    
    subgraph "CHECKER Features"
        CHECKER_DASH
        C1[Pending Queue]
        C2[Review Submission]
        C3[Review History]
    end
    
    style LOGIN fill:#E3F2FD
    style USER_DASH fill:#4CAF50,color:#fff
    style MAKER_DASH fill:#2196F3,color:#fff
    style CHECKER_DASH fill:#FF9800,color:#fff
```

---

## 🔐 Security Layers

```mermaid
graph TB
    subgraph "🌐 Frontend Security"
        F1[Route Guards<br/>PrivateRoute]
        F2[Token Storage<br/>LocalStorage]
        F3[Role-Based UI<br/>Conditional Rendering]
    end
    
    subgraph "🔒 API Security"
        A1[JWT Filter<br/>Token Validation]
        A2[Method Security<br/>@PreAuthorize]
        A3[Input Validation<br/>@Valid]
    end
    
    subgraph "💾 Database Security"
        D1[Password Hashing<br/>BCrypt]
        D2[Parameterized Queries<br/>JPA/Hibernate]
        D3[Data Isolation<br/>User-Scoped Queries]
    end
    
    subgraph "📋 Business Logic"
        B1[Separation of Duties<br/>Maker ≠ Checker]
        B2[Status Checks<br/>Only ACTIVE templates]
        B3[Ownership Checks<br/>User's own data]
    end
    
    F1 --> A1
    F2 --> A1
    F3 --> A2
    A1 --> A2
    A2 --> A3
    A3 --> B1
    B1 --> B2
    B2 --> B3
    B3 --> D1
    D1 --> D2
    D2 --> D3
    
    style F1 fill:#E3F2FD
    style A1 fill:#2196F3,color:#fff
    style D1 fill:#4CAF50,color:#fff
    style B1 fill:#FF9800,color:#fff
```

---

## 📈 Data Flow - Complete Journey

```mermaid
flowchart TD
    subgraph "📱 Input"
        SMS[Banking SMS<br/>from Bank]
        USER[User Browser]
    end
    
    subgraph "🎨 Frontend"
        UI[React UI<br/>Parse Form]
        API_CLIENT[API Service<br/>Axios + JWT]
    end
    
    subgraph "⚙️ Backend API"
        CONTROLLER[Controller<br/>@PostMapping]
        AUTH[JWT Filter<br/>Validate Token]
        SERVICE[Service Layer<br/>Business Logic]
    end
    
    subgraph "🧠 Parser Engine"
        FIND[Find Templates<br/>by Sender]
        MATCH[Regex Matching<br/>Extract Fields]
        CATEGORIZE[Auto-Categorize<br/>Merchant Detection]
    end
    
    subgraph "💾 Database"
        TEMPLATE_DB[(Regex Templates)]
        TXN_DB[(Transactions)]
    end
    
    subgraph "📊 Output"
        RESPONSE[API Response<br/>Extracted Fields]
        DISPLAY[UI Display<br/>Transaction Details]
        ANALYTICS[Dashboard<br/>Charts & Insights]
    end
    
    SMS --> USER
    USER --> UI
    UI --> API_CLIENT
    API_CLIENT -->|POST /parse<br/>+ JWT Token| CONTROLLER
    CONTROLLER --> AUTH
    AUTH --> SERVICE
    SERVICE --> FIND
    FIND --> TEMPLATE_DB
    TEMPLATE_DB --> MATCH
    MATCH --> CATEGORIZE
    CATEGORIZE --> SERVICE
    SERVICE --> TXN_DB
    SERVICE --> RESPONSE
    RESPONSE --> API_CLIENT
    API_CLIENT --> DISPLAY
    DISPLAY --> USER
    TXN_DB --> ANALYTICS
    ANALYTICS --> USER
    
    style SMS fill:#E3F2FD
    style MATCH fill:#E91E63,color:#fff
    style TXN_DB fill:#4CAF50,color:#fff
    style ANALYTICS fill:#9C27B0,color:#fff
```

---

## 🎯 Key Metrics Dashboard Flow

```mermaid
graph LR
    subgraph "💾 Data Sources"
        TXN[(All Transactions<br/>by User)]
    end
    
    subgraph "📊 Calculations"
        C1[Total Credits<br/>SUM where TYPE=CREDIT]
        C2[Total Debits<br/>SUM where TYPE=DEBIT]
        C3[Current Balance<br/>Latest Transaction]
        C4[Category Breakdown<br/>GROUP BY Category]
        C5[Monthly Trend<br/>GROUP BY Month]
    end
    
    subgraph "📈 Dashboard Widgets"
        W1[💰 Balance Card]
        W2[📊 Income vs Expense]
        W3[🎂 Pie Chart<br/>Category Spending]
        W4[📈 Line Chart<br/>Monthly Trend]
        W5[📋 Recent Transactions]
    end
    
    TXN --> C1
    TXN --> C2
    TXN --> C3
    TXN --> C4
    TXN --> C5
    
    C1 --> W1
    C2 --> W1
    C3 --> W1
    C1 --> W2
    C2 --> W2
    C4 --> W3
    C5 --> W4
    TXN --> W5
    
    style TXN fill:#4CAF50,color:#fff
    style W1 fill:#2196F3,color:#fff
    style W3 fill:#E91E63,color:#fff
    style W4 fill:#9C27B0,color:#fff
```

---

## 🎬 Presentation Slide Suggestions

### Slide 1: Title
- **Finance Manager**
- SMS-Based Transaction Management
- With Maker-Checker Workflow

### Slide 2: Problem Statement
- Show: Manual transaction tracking issues
- Use: Pain points diagram

### Slide 3: Solution Overview
- Show: System architecture diagram
- Highlight: Automated SMS parsing

### Slide 4: Key Innovation
- Show: Named capturing groups diagram
- Explain: Regex template system

### Slide 5: User Roles
- Show: Role-based access diagram
- Explain: USER, MAKER, CHECKER

### Slide 6: SMS Parser Engine
- Show: Parser engine detailed flow
- Demo: Live SMS parsing

### Slide 7: Maker-Checker Workflow
- Show: Both workflow diagrams
- Explain: Separation of duties

### Slide 8: Security Features
- Show: Security layers diagram
- Highlight: JWT, BCrypt, RBAC

### Slide 9: Tech Stack
- Show: Architecture with tech stack
- Mention: Spring Boot + React

### Slide 10: Demo
- Live demo of the system
- Show all three dashboards

### Slide 11: Future Enhancements
- ML integration
- Mobile app
- Advanced analytics

### Slide 12: Conclusion
- Key takeaways
- Q&A

---

**These diagrams are rendered using Mermaid.**  
**You can copy them to:**
- Markdown preview tools
- Mermaid Live Editor (https://mermaid.live/)
- GitHub README (auto-renders)
- Presentation tools supporting Mermaid

**Or export as images for PowerPoint/Google Slides**
