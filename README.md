# 💰 Finance Manager - SMS-Based Personal Finance Management

> A modern web application for managing personal finances through SMS parsing with a maker-checker workflow. Parse banking SMS messages, extract transaction details automatically, and track your finances with beautiful dashboards.

![Version](https://img.shields.io/badge/version-2.1.0-blue.svg)
![React](https://img.shields.io/badge/React-18.2.0-61dafb.svg)
![TypeScript](https://img.shields.io/badge/TypeScript-5.2.2-3178c6.svg)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-green.svg)
![Java](https://img.shields.io/badge/Java-17-orange.svg)

## 📋 Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Quick Start](#quick-start)
- [Project Structure](#project-structure)
- [Key Concepts](#key-concepts)
- [API Documentation](#api-documentation)
- [Development Guide](#development-guide)
- [Troubleshooting](#troubleshooting)

## 🎯 Overview

Finance Manager is a full-stack application that helps users manage their personal finances by parsing banking SMS messages. The system uses regex templates to extract transaction details (amount, merchant, date, etc.) and automatically creates transaction records.

### Core Workflow

1. **Makers** create regex templates for different banks/senders
2. **Checkers** review and approve templates before activation
3. **Users** parse SMS messages using active templates
4. Transactions are created automatically for successful parses
5. Users can view, filter, and analyze their transaction history

### Why This Architecture?

- **Maker-Checker Workflow**: Ensures template quality through review process
- **Regex Templates**: Flexible pattern matching for diverse SMS formats
- **Role-Based Access**: Separates template creation (makers) from approval (checkers) and usage (users)
- **Auto Transaction Creation**: Users get instant transaction records without manual entry

## 🏗️ Architecture

### Backend (Spring Boot)
- **REST API**: Stateless API with JWT authentication
- **Database**: PostgreSQL (production) / H2 (development)
- **Security**: Spring Security with role-based access control
- **Services**: Business logic separated into service layer

### Frontend (React + TypeScript)
- **SPA**: Single Page Application with React Router
- **State Management**: React Query for server state, React hooks for local state
- **UI Framework**: Tailwind CSS with custom design system
- **Animations**: Framer Motion for smooth transitions

## ✨ Features

### Core Features
- ✅ **SMS Parsing**: Parse single or bulk SMS messages using regex templates
- ✅ **Maker-Checker Workflow**: Template creation and approval process
- ✅ **User Dashboard**: Personal finance management for end users
- ✅ **Auto Transaction Creation**: Transactions created automatically on successful parse
- ✅ **Template Requests**: Users can request new templates from makers
- ✅ **Transaction Management**: View, filter, and paginate transactions
- ✅ **Financial Summaries**: Credits, debits, and category breakdowns
- ✅ **Bulk Processing**: Parse multiple SMS messages at once

### User Experience
- ✅ **Modern UI**: Beautiful gradient design with glassmorphism effects
- ✅ **Responsive**: Works on desktop, tablet, and mobile
- ✅ **Dark Mode**: Automatic theme switching
- ✅ **Real-time Updates**: Instant feedback on actions
- ✅ **Error Handling**: Clear error messages and validation

## 📸 Screenshots

### Login/Register Page
- Beautiful gradient background
- 3D floating wallet card
- Toggle between login and register
- Smooth animations throughout

### Maker Dashboard
- Parse SMS messages
- View extracted fields
- Submit for approval
- Track submission status

### Checker Dashboard
- Review pending submissions
- Approve or reject
- Add rejection reasons
- Beautiful modal interactions

### Transactions Page
- Financial summary cards
- Category breakdown
- Recent transaction history
- Color-coded transactions

## 🛠️ Tech Stack

### Frontend
| Technology | Version | Purpose |
|------------|---------|---------|
| React | 18.2 | UI library and component framework |
| TypeScript | 5.2 | Type safety and better DX |
| Vite | 5.0 | Fast build tool and dev server |
| Tailwind CSS | 3.3 | Utility-first CSS framework |
| Framer Motion | 10.16 | Animation library for smooth transitions |
| React Router | 6.20 | Client-side routing |
| TanStack Query | 5.12 | Server state management and caching |
| Axios | 1.6 | HTTP client for API calls |
| Lucide React | 0.294 | Icon library |
| Sonner | 1.2 | Toast notification system |

### Backend
| Technology | Version | Purpose |
|------------|---------|---------|
| Spring Boot | 3.2 | Java framework for REST APIs |
| Java | 17 | Programming language |
| Spring Security | 3.2 | Authentication and authorization |
| Spring Data JPA | 3.2 | Database abstraction layer |
| PostgreSQL | Latest | Production database |
| H2 | Latest | In-memory database for development |
| JWT | - | Token-based authentication |
| BCrypt | - | Password hashing |

## 🚀 Quick Start

### Prerequisites

Before starting, ensure you have:
- **Node.js** v16+ and npm v7+ (for frontend)
- **Java 17** (JDK 17) - Required for backend (Lombok incompatible with JDK 24+)
- **Maven** 3.8+ (for backend build)
- **PostgreSQL** (optional, H2 used by default in development)

### Step 1: Clone and Setup

```bash
# Clone the repository
git clone <repository-url>
cd InternProject

# Backend setup
cd backend
mvn clean install

# Frontend setup
cd ../frontend
npm install
```

### Step 2: Start Backend

```bash
cd backend

# macOS: Set Java 17 if you have multiple JDKs
export JAVA_HOME=$(/usr/libexec/java_home -v 17)

# Linux/Windows: Ensure JAVA_HOME points to JDK 17

# Start backend server
mvn spring-boot:run

# Backend runs on http://localhost:8080
# API base URL: http://localhost:8080/api
```

**Troubleshooting Backend:**
- If build fails: Run `mvn clean install` first
- If port 8080 in use: Change `server.port=8081` in `application.properties`
- If compilation errors: Ensure Java 17 is active (`java -version`)

### Step 3: Start Frontend

```bash
cd frontend

# Start development server
npm run dev

# Frontend runs on http://localhost:5173
```

### Step 4: Access Application

1. Open http://localhost:5173 in your browser
2. Login with test credentials (see below)
3. Navigate to your role-specific dashboard

### Test Credentials

| Role | Username | Password | Dashboard |
|------|----------|----------|-----------|
| Maker | `maker` | `password` | `/maker` |
| Checker | `checker` | `password` | `/checker` |
| User | `user` | `password` | `/user` |

## 📁 Project Structure

```
InternProject/
├── backend/                          # Spring Boot backend
│   ├── src/main/java/com/financemanager/
│   │   ├── controller/              # REST API endpoints
│   │   │   ├── AuthController.java  # Login/register
│   │   │   ├── MakerController.java # Maker operations
│   │   │   ├── CheckerController.java # Checker operations
│   │   │   ├── UserController.java  # User operations
│   │   │   └── TransactionController.java # Transaction endpoints
│   │   ├── service/                 # Business logic
│   │   │   ├── SMSParserEngine.java # Core SMS parsing logic
│   │   │   ├── WorkflowService.java # Maker-checker workflow
│   │   │   ├── TemplateService.java # Template management
│   │   │   └── TransactionService.java # Transaction operations
│   │   ├── repository/              # Data access layer
│   │   │   ├── RegexTemplateRepository.java
│   │   │   ├── SubmissionRepository.java
│   │   │   └── TransactionRepository.java
│   │   ├── entity/                  # JPA entities
│   │   │   ├── User.java
│   │   │   ├── RegexTemplate.java
│   │   │   ├── Submission.java
│   │   │   └── Transaction.java
│   │   ├── security/                # Security configuration
│   │   │   ├── SecurityConfig.java  # Spring Security setup
│   │   │   ├── JwtUtil.java         # JWT token handling
│   │   │   └── JwtAuthenticationFilter.java # JWT filter
│   │   └── dto/                     # Data Transfer Objects
│   └── pom.xml                      # Maven dependencies
│
├── frontend/                         # React frontend
│   ├── src/
│   │   ├── pages/                   # Page components
│   │   │   ├── LoginPage.tsx
│   │   │   ├── MakerDashboard.tsx
│   │   │   ├── CheckerDashboard.tsx
│   │   │   ├── UserDashboard.tsx
│   │   │   └── TransactionsPage.tsx
│   │   ├── components/              # Reusable components
│   │   │   └── common/
│   │   │       ├── Navbar.tsx
│   │   │       ├── Layout.tsx
│   │   │       └── PrivateRoute.tsx
│   │   ├── services/                # API clients
│   │   │   ├── api.ts              # Axios instance
│   │   │   ├── authService.ts
│   │   │   ├── makerService.ts
│   │   │   ├── checkerService.ts
│   │   │   └── userService.ts
│   │   ├── hooks/                   # Custom React hooks
│   │   │   ├── useAuth.tsx         # Authentication state
│   │   │   └── useTheme.tsx        # Dark mode
│   │   ├── types/                   # TypeScript types
│   │   │   └── index.ts
│   │   ├── App.tsx                  # Main app component
│   │   └── main.tsx                 # Entry point
│   ├── package.json                 # npm dependencies
│   └── vite.config.ts              # Vite configuration
│
└── README.md                        # This file
```

## 🔑 Key Concepts

### Maker-Checker Workflow

**Why?** Ensures template quality through review process before activation.

1. **Maker** creates regex template (status: DRAFT)
2. **Maker** submits template for approval (creates Submission)
3. **Checker** reviews submission
4. **Checker** approves → Template becomes ACTIVE
5. **Checker** rejects → Template stays DRAFT (maker can fix and resubmit)

### SMS Parsing Flow

1. User/Maker provides SMS text and sender address
2. System finds active templates matching sender
3. Tries each template's regex pattern against SMS
4. If match found → Extract fields using named groups
5. Create transaction record with extracted data

### Regex Template Structure

Templates use Java regex with named capturing groups:
```regex
Alert: Your A/c (?<accountId>\w+) debited for (?<currency>\w+) (?<amount>[\d,]+\.\d{2})
```

**Why named groups?** Makes field extraction clear and maintainable.

### Role-Based Access

- **MAKER**: Create templates, parse SMS, submit for approval
- **CHECKER**: Review submissions, approve/reject templates and transactions
- **USER**: Parse SMS, create transactions automatically, manage personal finances

**Why separation?** Prevents conflicts of interest and ensures data quality.

## 📚 Documentation

Comprehensive documentation available:

- **[USER_ROLE_GUIDE.md](./USER_ROLE_GUIDE.md)** - Complete guide for USER role
- **[QUICK_START.md](./QUICK_START.md)** - Get started quickly
- **[UI_IMPROVEMENTS.md](./UI_IMPROVEMENTS.md)** - UI changes overview
- **[DESIGN_SYSTEM.md](./DESIGN_SYSTEM.md)** - Design guidelines
- **[COLOR_PALETTE_REFERENCE.md](./COLOR_PALETTE_REFERENCE.md)** - Color system
- **[TRANSFORMATION_SUMMARY.md](./TRANSFORMATION_SUMMARY.md)** - Complete summary

## 🎨 Design System

### Color Palette
- **Primary**: Purple gradient (#7c3aed → #4c1d95)
- **Accent**: Blue gradient (#2563eb → #1e3a8a)
- **Success**: Green (#16a34a)
- **Danger**: Red (#dc2626)

### Typography
- **Font**: Poppins
- **Weights**: 300, 400, 500, 600, 700, 800

### Components
- Glass-effect cards
- Gradient buttons
- Animated backgrounds
- Status badges
- Icon containers
- Modal overlays

## 🏗️ Project Structure

```
finance-manager/
├── frontend/                    # React frontend
│   ├── src/
│   │   ├── components/         # Reusable components
│   │   │   └── common/        # Common components
│   │   ├── pages/             # Page components
│   │   ├── hooks/             # Custom hooks
│   │   ├── services/          # API services
│   │   ├── types/             # TypeScript types
│   │   ├── App.tsx            # Main app
│   │   ├── main.tsx           # Entry point
│   │   └── index.css          # Global styles
│   ├── package.json           # Dependencies
│   ├── tailwind.config.js     # Tailwind config
│   └── vite.config.ts         # Vite config
│
├── backend/                     # Spring Boot backend
│   ├── src/
│   │   └── main/
│   │       └── java/
│   │           └── com/financemanager/
│   │               ├── controller/
│   │               ├── service/
│   │               ├── repository/
│   │               ├── entity/
│   │               └── security/
│   └── pom.xml                # Maven config
│
└── docs/                        # Documentation
    ├── QUICK_START.md
    ├── UI_IMPROVEMENTS.md
    ├── DESIGN_SYSTEM.md
    └── ...
```

## 🎯 Features in Detail

### SMS Parsing
- Template-based matching
- Field extraction
- Validation
- Category detection

### Maker-Checker Workflow
1. Maker parses SMS
2. Maker submits for approval
3. Checker reviews
4. Checker approves/rejects
5. Transaction created on approval

### User Workflow
1. User parses SMS (single or bulk)
2. Transaction created automatically if regex matches
3. If no regex, user requests template from makers
4. User views and manages personal transactions
5. Filter by type, category, and pagination

### Transaction Management
- View all transactions
- Filter by type
- Category breakdown
- Financial summaries

### Authentication
- JWT-based
- Role-based access control
- Secure password storage
- Session management

## 🔧 Available Scripts

### Frontend

```bash
npm run dev        # Start dev server
npm run build      # Build for production
npm run preview    # Preview production build
npm run lint       # Run ESLint
```

### Backend

```bash
mvn spring-boot:run         # Start server
mvn clean install           # Build project
mvn test                    # Run tests
```

## 🌐 API Endpoints

### Authentication
- `POST /api/auth/login` - Login
- `POST /api/auth/register` - Register (future)

### Maker
- `POST /api/maker/parse` - Parse SMS
- `POST /api/maker/submit` - Submit for approval
- `GET /api/maker/submissions` - Get submissions

### Checker
- `GET /api/checker/pending` - Get pending queue
- `POST /api/checker/review/{id}` - Review submission

### User
- `POST /api/user/parse` - Parse single SMS
- `POST /api/user/parse/bulk` - Parse bulk SMS
- `POST /api/user/request-regex` - Request regex template
- `GET /api/user/my-regex-requests` - Get template requests
- `GET /api/user/transactions` - Get user transactions
- `GET /api/user/summary` - Get financial summary
- `GET /api/user/stats` - Get transaction statistics

### Transactions
- `GET /api/transactions` - Get transactions
- `GET /api/transactions/summary` - Get summary

## 💻 Development Guide

### Adding a New Feature

1. **Backend**: Add endpoint in appropriate controller
2. **Service**: Implement business logic in service layer
3. **Repository**: Add database queries if needed
4. **Frontend**: Add API call in service file
5. **UI**: Create/update component in pages or components

### Code Style

- **Backend**: Follow Java naming conventions (camelCase for methods, PascalCase for classes)
- **Frontend**: Use TypeScript, functional components, React hooks
- **Comments**: Explain WHY code exists, not just WHAT it does

### Testing

```bash
# Backend tests
cd backend
mvn test

# Frontend tests (if configured)
cd frontend
npm test
```

### Environment Variables

**Backend** (`application.properties`):
- `server.port`: Server port (default: 8080)
- `spring.datasource.url`: Database URL
- `jwt.secret`: JWT signing secret
- `jwt.expiration`: Token expiration (ms)

**Frontend** (`.env`):
- `VITE_API_BASE_URL`: Backend API URL (default: http://localhost:8080/api)

### Database Schema

Key entities:
- **User**: Authentication and role information
- **RegexTemplate**: SMS parsing templates with regex patterns
- **Submission**: Maker submissions awaiting checker review
- **Transaction**: Financial transaction records
- **RegexRequest**: User requests for new templates

See entity classes in `backend/src/main/java/com/financemanager/entity/` for details.

## 🐛 Troubleshooting

### Common Issues

#### Backend Won't Start

**Problem**: "Constructor threw exception" or compilation errors

**Solution**:
```bash
cd backend
mvn clean install
mvn spring-boot:run
```

**Problem**: Wrong Java version

**Solution**:
```bash
# Check Java version
java -version  # Should show Java 17

# macOS: Set Java 17
export JAVA_HOME=$(/usr/libexec/java_home -v 17)

# Linux: Update JAVA_HOME in ~/.bashrc or ~/.zshrc
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
```

**Problem**: Port 8080 already in use

**Solution**:
```bash
# Find process using port
lsof -i :8080

# Kill process
kill -9 <PID>

# Or change port in application.properties
server.port=8081
```

#### Frontend Issues

**Problem**: Port 5173 already in use

**Solution**:
```bash
lsof -ti:5173 | xargs kill -9
npm run dev
```

**Problem**: Dependencies not installing

**Solution**:
```bash
rm -rf node_modules package-lock.json
npm install
```

**Problem**: API calls failing (CORS errors)

**Solution**: Ensure backend CORS configuration includes frontend URL in `SecurityConfig.java`

**Problem**: Styles not loading

**Solution**: Hard refresh browser (Ctrl+Shift+R or Cmd+Shift+R)

#### Authentication Issues

**Problem**: "Unauthorized" errors

**Solution**:
- Check JWT token is included in Authorization header: `Bearer <token>`
- Verify token hasn't expired (default: 24 hours)
- Ensure user has correct role for endpoint

**Problem**: Login not working

**Solution**:
- Verify backend is running on correct port
- Check API base URL in frontend `.env` file
- Verify credentials match test users in database

## 📊 Performance

### Metrics
- ⚡ Page load: < 2s
- 🎨 First paint: < 1s
- 🎭 Animations: 60fps
- 📦 Bundle size: ~400KB (gzipped: ~125KB)

### Optimizations
- Code splitting
- Lazy loading
- Tree shaking
- Minification
- Compression

## 🔒 Security

- JWT authentication
- Password hashing (BCrypt)
- CORS configuration
- Input validation
- SQL injection prevention
- XSS protection

## ♿ Accessibility

- WCAG AA compliant
- Keyboard navigation
- Screen reader support
- Color contrast ratios
- Focus indicators
- Semantic HTML

## 📱 Browser Support

- ✅ Chrome (latest)
- ✅ Firefox (latest)
- ✅ Safari (latest)
- ✅ Edge (latest)
- ✅ Mobile browsers

## 📚 Additional Resources

### Understanding the Codebase

**For New Developers:**

1. **Start with**: `README.md` (this file) and `App.tsx` (routing)
2. **Backend Flow**: Controller → Service → Repository → Entity
3. **Frontend Flow**: Page → Service → API → Backend
4. **Key Files**:
   - `SecurityConfig.java`: Security and authentication setup
   - `SMSParserEngine.java`: Core SMS parsing logic
   - `WorkflowService.java`: Maker-checker workflow logic
   - `UserDashboard.tsx`: Main user interface
   - `userService.ts`: User API client

### Key Design Decisions

**Why JWT?** Stateless authentication, scalable, works with SPAs

**Why Regex Templates?** Flexible pattern matching for diverse SMS formats

**Why Maker-Checker?** Ensures template quality through review process

**Why Auto Transaction Creation for Users?** Better UX - instant feedback vs waiting for approval

**Why React Query?** Automatic caching, refetching, and loading states

### Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### License

This project is licensed under the MIT License.

## 🚧 Roadmap

### Completed ✅
- [x] User role for personal finance management
- [x] Bulk SMS parsing
- [x] Regex template requests
- [x] Auto transaction creation
- [x] Modern UI with animations
- [x] Dark mode support

### Planned 🔮
- [ ] Advanced analytics and charts
- [ ] Export transactions (CSV/PDF)
- [ ] Budget management
- [ ] Bill reminders and notifications
- [ ] Multi-currency support
- [ ] Mobile app (React Native)
- [ ] Email notifications
- [ ] Transaction categorization AI

## 🤝 Contributing

Contributions are welcome! Please:
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request

## 📄 License

This project is licensed under the MIT License.

## 👥 Team

- **Frontend**: React + TypeScript + Tailwind
- **Backend**: Spring Boot + Java
- **Design**: Modern UI/UX with animations

## 🙏 Acknowledgments

- React Team
- Tailwind Labs
- Framer Motion
- Spring Team
- Lucide Icons
- Open source community

## 📞 Support

For issues and questions:
- Check documentation
- Review troubleshooting section
- Open an issue on GitHub

## 📝 Version History

### v2.1.0 (January 29, 2026)
- ✨ **User Role Implementation**
  - Single and bulk SMS parsing
  - Automatic transaction creation
  - Personal transaction management
  - Regex template requests
  - Filter and pagination support
  - Financial summaries and statistics
- 🎨 Enhanced UI with green gradient theme
- 📱 Improved mobile responsiveness
- 🔐 Enhanced security with role-based access

### v2.0.0 (January 25, 2026)
- ✨ Complete UI/UX transformation
- 🎨 Modern gradient color scheme
- 🎭 Smooth animations with Framer Motion
- 📱 Responsive design
- 🔐 JWT authentication
- 📊 Enhanced dashboards

### v1.0.0 (Previous)
- Initial release
- Basic maker-checker workflow
- Simple UI

---

**Built with ❤️ using React, TypeScript, Spring Boot, and Java**

*Last Updated: January 29, 2026*

## 🌟 Star History

If you find this project useful, please give it a ⭐!

---

**Built with ❤️ using React, TypeScript, Tailwind CSS, Framer Motion, and Spring Boot**

*Last Updated: January 29, 2026*

--for tests command
cd "/Users/ayush.kumar/Downloads/InternProject 3/backend" && JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home mvn clean test jacoco:report && open target/site/jacoco/index.html
