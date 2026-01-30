# Finance Manager Backend

Spring Boot backend for Personal Finance Management System with SMS parsing and maker-checker workflow.

## Tech Stack

- Java 17
- Spring Boot 3.1.5
- Spring Security 6 with JWT
- MySQL 8
- Hibernate/JPA
- Maven
- Lombok

## Features

### 1. Authentication & Authorization
- JWT-based stateless authentication
- Role-based access control (MAKER and CHECKER roles)
- BCrypt password hashing
- Token expiration: 24 hours

### 2. SMS Parser Engine
- Regex-based SMS parsing with named capturing groups
- Multiple template support per bank
- Auto-categorization of transactions
- BigDecimal precision for financial calculations

### 3. Maker-Checker Workflow
- Separation of duties (makers cannot approve their own work)
- Template lifecycle: DRAFT → PENDING_APPROVAL → ACTIVE → DEPRECATED
- Submission queue for checker review
- Audit trail of all actions

### 4. Transaction Management
- Financial analytics and summaries
- Category-wise spending breakdown
- Date range filters
- Pagination support

## API Endpoints

### Authentication (`/api/auth`)
- `POST /register` - Register new user
- `POST /login` - Login and get JWT token

### Maker (`/api/maker`)
- `POST /parse-sms` - Parse SMS using active templates
- `POST /submit-parsed-sms` - Submit parsed SMS for approval
- `POST /create-template` - Create new regex template
- `POST /test-regex` - Test regex pattern
- `POST /submit-template/{id}` - Submit template for approval
- `GET /my-submissions` - Get maker's submissions
- `GET /my-templates` - Get maker's templates

### Checker (`/api/checker`)
- `GET /pending-queue` - Get pending approvals
- `POST /review-submission/{id}` - Approve or reject submission
- `GET /review-history` - Get review history

### Transactions (`/api/transactions`)
- `GET /my-transactions` - Get transactions with filters
- `GET /summary` - Get financial summary
- `GET /categories` - Get category breakdown

## Database Schema

### users
- User credentials and roles

### regex_templates
- SMS parsing templates with regex patterns

### submissions
- Maker-checker approval queue

### transactions
- Approved financial transactions

## Setup Instructions

### Prerequisites
- Java 17
- Maven 3.6+
- MySQL 8.0+

### Database Setup
```sql
CREATE DATABASE finance_manager;
```

Update `application.properties` with your MySQL credentials:
```properties
spring.datasource.username=your_username
spring.datasource.password=your_password
```

### Run Application
```bash
cd backend
mvn spring-boot:run
```

Server starts on `http://localhost:8080`

### Build
```bash
mvn clean package
```

## Security Notes

1. **JWT Secret**: Change the JWT secret in production and store in environment variables
2. **Password Policy**: Minimum 8 characters with uppercase, number, and special character
3. **BigDecimal**: All currency calculations use BigDecimal for precision
4. **Regex Safety**: Patterns validated before activation to prevent catastrophic backtracking

## Example Regex Pattern

HDFC Debit UPI:
```regex
(?i)A/c\\s+(?<accountId>[X\\d]+)\\s+debited\\s+for\\s+(?<currency>[A-Z]{3})\\s+(?<amount>[\\d,.]+)\\s+on\\s+(?<date>[\\d\\-\\w]+)\\s+via\\s+(?<mode>\\w+)\\s+to\\s+(?<merchant>[^.]+)\\.\\s+Avl\\s+Bal:\\s+[A-Z]{3}\\s+(?<balance>[\\d,.]+)
```

Sample SMS:
```
A/c XX1234 debited for INR 1,500.00 on 10-Jan-25 via UPI to AMAZON. Avl Bal: INR 45,000.00
```

Extracted fields:
- `accountId`: XX1234
- `amount`: 1,500.00
- `date`: 10-Jan-25
- `mode`: UPI
- `merchant`: AMAZON
- `balance`: 45,000.00
- `currency`: INR

## Testing

Run tests:
```bash
mvn test
```

## API Documentation

When running, access Swagger UI (if configured) or use the provided Postman collection.

## License

MIT
