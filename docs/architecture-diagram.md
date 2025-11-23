# D E F E C T R I X Architecture Diagram

## High-Level System Architecture

```mermaid
graph TB
    subgraph "Client Layer"
        Browser[Web Browser]
        Mobile[Mobile Device]
    end

    subgraph "Presentation Layer"
        React[React Frontend<br/>• React 18<br/>• Vite<br/>• Tailwind CSS<br/>• Axios<br/>• React Router]
    end

    subgraph "Application Layer"
        Spring[Spring Boot Backend<br/>• REST APIs<br/>• JWT Auth<br/>• Business Logic<br/>• Report Generation]
    end

    subgraph "Data Layer"
        MySQL[(MySQL Database<br/>• Users<br/>• Clients<br/>• Applications<br/>• Defects<br/>• VAPT Reports)]
    end

    subgraph "Infrastructure Layer"
        FileSystem[(File Storage<br/>• Reports<br/>• Signatures<br/>• PoCs)]
        Email[Email Service<br/>• Notifications<br/>• Alerts]
    end

    Browser --> React
    Mobile --> React
    React --> Spring
    Spring --> MySQL
    Spring --> FileSystem
    Spring --> Email

    style React fill:#e1f5fe
    style Spring fill:#f3e5f5
    style MySQL fill:#e8f5e8
    style FileSystem fill:#fff3e0
    style Email fill:#fce4ec
```

## Detailed Component Architecture

```mermaid
graph TB
    subgraph "Frontend Architecture"
        App[App.jsx<br/>Main Component]
        Pages[Pages<br/>• Dashboard<br/>• Clients<br/>• Applications<br/>• Defects<br/>• VAPT Reports]
        Components[Components<br/>• Header<br/>• Sidebar<br/>• Forms<br/>• Charts]
        Services[Services<br/>• API Client<br/>• Auth Service]
        Hooks[Hooks<br/>• useAuth<br/>• Custom Hooks]
    end

    subgraph "Backend Architecture"
        Controllers[Controllers<br/>• AuthController<br/>• ClientController<br/>• DefectController<br/>• VaptReportController]
        Services[Services<br/>• AuthService<br/>• ClientService<br/>• DefectService<br/>• VaptReportService]
        Repositories[Repositories<br/>• UserRepository<br/>• ClientRepository<br/>• DefectRepository<br/>• VaptReportRepository]
        Entities[Entities<br/>• User<br/>• Client<br/>• Application<br/>• Defect<br/>• VaptReport]
    end

    subgraph "Database Schema"
        Users[(users)]
        Clients[(clients)]
        Applications[(applications)]
        TestPlans[(test_plans)]
        Defects[(defects)]
        VaptReports[(vapt_reports)]
        VaptTestCases[(vapt_test_cases)]
        VaptPocs[(vapt_pocs)]
    end

    App --> Pages
    App --> Components
    Pages --> Services
    Pages --> Hooks
    Components --> Services

    Controllers --> Services
    Services --> Repositories
    Repositories --> Entities

    Users --> Clients
    Clients --> Applications
    Applications --> Defects
    TestPlans --> Defects
    VaptReports --> VaptTestCases
    VaptTestCases --> VaptPocs

    style Frontend fill:#e3f2fd
    style Backend fill:#f3e5f5
    style Database fill:#e8f5e8
```

## VAPT Report Generation Flow

```mermaid
flowchart TD
    A[User Initiates<br/>VAPT Report] --> B[Select Client &<br/>Application]
    B --> C[Choose Test Plans]
    C --> D[Initialize Report<br/>VaptReport Entity]
    D --> E[Create VaptTestCase<br/>Entities]
    E --> F[Execute Test Cases<br/>Update Status]
    F --> G[Upload PoCs<br/>Add Evidence]
    G --> H[Generate Report<br/>HTML Template]
    H --> I[Populate Dynamic<br/>Data & Charts]
    I --> J[Apply Styling<br/>& Formatting]
    J --> K[Generate Output<br/>HTML/PDF/DOCX]
    K --> L[Upload Signatures<br/>Final Approval]
    L --> M[Deliver Report<br/>to Client]

    style A fill:#e8f5e8
    style M fill:#c8e6c9
```

## Security Architecture

```mermaid
graph TB
    subgraph "Authentication"
        JWT[JWT Token<br/>Generation]
        Login[Login Endpoint<br/>/auth/login]
        Validate[Token Validation<br/>/auth/validate]
    end

    subgraph "Authorization"
        Roles[Role-Based Access<br/>ADMIN • TESTER • CLIENT]
        Guards[Security Guards<br/>@PreAuthorize]
        Filters[JWT Filters<br/>Request Interception]
    end

    subgraph "Data Protection"
        Validation[Input Validation<br/>Bean Validation]
        Sanitization[XSS Prevention<br/>Input Sanitization]
        Encryption[Password Hashing<br/>BCrypt]
    end

    subgraph "File Security"
        Upload[File Upload<br/>Type Validation]
        Storage[Secure Storage<br/>Access Control]
        Download[File Download<br/>Permission Check]
    end

    Login --> JWT
    JWT --> Validate
    Validate --> Roles
    Roles --> Guards
    Guards --> Filters

    Validation --> Sanitization
    Sanitization --> Encryption

    Upload --> Storage
    Storage --> Download

    style Authentication fill:#e8f5e8
    style Authorization fill:#fff3e0
    style Data fill:#fce4ec
    style File fill:#f3e5f5
```

## Deployment Architecture

```mermaid
graph TB
    subgraph "Development"
        DevDB[(H2 Database<br/>In-Memory)]
        DevServer[Spring Boot Dev<br/>localhost:8080]
        DevFrontend[Vite Dev Server<br/>localhost:3000]
    end

    subgraph "Production"
        ProdDB[(MySQL Database<br/>Production)]
        ProdServer[Spring Boot<br/>Embedded Tomcat]
        ProdFrontend[Static Files<br/>Nginx/Apache]
        ProdFiles[(File Storage<br/>Local/Cloud)]
    end

    subgraph "Infrastructure"
        Nginx[Nginx Reverse Proxy<br/>SSL Termination]
        SSL[SSL/TLS<br/>HTTPS]
        Monitoring[Monitoring<br/>Actuator/Metrics]
        Logging[Logging<br/>Structured Logs]
    end

    DevDB --> DevServer
    DevServer --> DevFrontend

    ProdDB --> ProdServer
    ProdServer --> ProdFiles
    ProdFrontend --> ProdServer

    Nginx --> ProdFrontend
    Nginx --> ProdServer
    SSL --> Nginx
    Monitoring --> ProdServer
    Logging --> ProdServer

    style Development fill:#e3f2fd
    style Production fill:#c8e6c9
    style Infrastructure fill:#fff3e0
```

## Data Flow Architecture

```mermaid
sequenceDiagram
    participant U as User
    participant F as Frontend
    participant B as Backend API
    participant DB as Database
    participant FS as File System

    U->>F: Login Request
    F->>B: POST /auth/login
    B->>DB: Validate Credentials
    DB-->>B: User Data
    B-->>F: JWT Token
    F-->>U: Login Success

    U->>F: Create VAPT Report
    F->>B: POST /vapt-reports/initialize
    B->>DB: Create VaptReport
    B->>DB: Create VaptTestCases
    DB-->>B: Report Data
    B-->>F: Report with Test Cases

    U->>F: Update Test Case
    F->>B: PUT /vapt-reports/test-cases/{id}
    B->>DB: Update VaptTestCase
    B->>DB: Update Report Counts
    DB-->>B: Updated Data
    B-->>F: Success Response

    U->>F: Upload PoC
    F->>B: POST /test-cases/{id}/pocs (multipart)
    B->>FS: Save File
    B->>DB: Create VaptPoc Record
    DB-->>B: PoC Data
    B-->>F: Upload Success

    U->>F: Generate Report
    F->>B: POST /vapt-reports/{id}/generate
    B->>DB: Fetch Report Data
    B->>B: Generate HTML Template
    B->>FS: Save HTML Report
    B->>B: Generate PDF/DOCX (optional)
    FS-->>B: File Paths
    B-->>F: Report URLs

    U->>F: View Report
    F->>B: GET /vapt-reports/view/{id}/html
    B->>FS: Read HTML File
    FS-->>B: HTML Content
    B-->>F: HTML Response
    F-->>U: Rendered Report
```

## Component Interaction Diagram

```mermaid
graph TD
    subgraph "User Interface"
        LoginPage[Login Page]
        Dashboard[Dashboard]
        ClientMgmt[Client Management]
        AppMgmt[Application Management]
        DefectTracking[Defect Tracking]
        VaptReporting[VAPT Reporting]
    end

    subgraph "API Gateway"
        AuthAPI[Authentication API]
        ClientAPI[Client API]
        AppAPI[Application API]
        DefectAPI[Defect API]
        VaptAPI[VAPT Report API]
        DashboardAPI[Dashboard API]
    end

    subgraph "Business Services"
        AuthService[Authentication Service]
        ClientService[Client Service]
        AppService[Application Service]
        DefectService[Defect Service]
        VaptService[VAPT Report Service<br/>• Report Generation<br/>• Chart Creation<br/>• File Processing]
        DashboardService[Dashboard Service<br/>• Metrics Calculation<br/>• Chart Generation]
    end

    subgraph "Data Access"
        UserRepo[User Repository]
        ClientRepo[Client Repository]
        AppRepo[Application Repository]
        DefectRepo[Defect Repository]
        VaptRepo[VAPT Repository]
        TestPlanRepo[Test Plan Repository]
    end

    LoginPage --> AuthAPI
    Dashboard --> DashboardAPI
    ClientMgmt --> ClientAPI
    AppMgmt --> AppAPI
    DefectTracking --> DefectAPI
    VaptReporting --> VaptAPI

    AuthAPI --> AuthService
    ClientAPI --> ClientService
    AppAPI --> AppService
    DefectAPI --> DefectService
    VaptAPI --> VaptService
    DashboardAPI --> DashboardService

    AuthService --> UserRepo
    ClientService --> ClientRepo
    AppService --> AppRepo
    DefectService --> DefectRepo
    VaptService --> VaptRepo
    VaptService --> TestPlanRepo
    DashboardService --> DefectRepo
    DashboardService --> ClientRepo

    style User fill:#e3f2fd
    style API fill:#f3e5f5
    style Business fill:#e8f5e8
    style Data fill:#fff3e0
```

## Technology Integration Diagram

```mermaid
graph LR
    subgraph "Frontend Technologies"
        React[React 18<br/>Component Library]
        Vite[Vite<br/>Build Tool]
        Tailwind[Tailwind CSS<br/>Styling]
        Axios[Axios<br/>HTTP Client]
        Router[React Router<br/>Navigation]
        Charts[Recharts<br/>Data Visualization]
    end

    subgraph "Backend Technologies"
        SpringBoot[Spring Boot<br/>Framework]
        SpringData[Spring Data JPA<br/>ORM]
        SpringSecurity[Spring Security<br/>Authentication]
        JWT[JWT<br/>Token Management]
        Validation[Bean Validation<br/>Input Validation]
    end

    subgraph "Database Technologies"
        MySQL[MySQL 8.0+<br/>Primary Database]
        H2[H2<br/>Test Database]
        JPA[JPA/Hibernate<br/>ORM Mapping]
    end

    subgraph "External Libraries"
        POI[Apache POI<br/>Document Generation]
        JFreeChart[JFreeChart<br/>Chart Generation]
        IText[iText<br/>PDF Generation]
        Jackson[Jackson<br/>JSON Processing]
        BCrypt[BCrypt<br/>Password Hashing]
    end

    React --> Axios
    React --> Router
    React --> Charts
    Axios --> SpringBoot
    SpringBoot --> SpringData
    SpringBoot --> SpringSecurity
    SpringSecurity --> JWT
    SpringBoot --> Validation
    SpringData --> MySQL
    SpringData --> H2
    SpringData --> JPA
    SpringBoot --> POI
    SpringBoot --> JFreeChart
    SpringBoot --> IText
    SpringBoot --> Jackson
    SpringSecurity --> BCrypt

    style Frontend fill:#e3f2fd
    style Backend fill:#f3e5f5
    style Database fill:#e8f5e8
    style External fill:#fff3e0
```

## Performance & Scalability Architecture

```mermaid
graph TB
    subgraph "Load Balancing"
        LB[Load Balancer<br/>Nginx/HAProxy]
        App1[App Server 1]
        App2[App Server 2]
        App3[App Server 3]
    end

    subgraph "Application Cluster"
        Cache[Redis Cache<br/>Session/Data Cache]
        Queue[Message Queue<br/>Report Generation]
        Search[Elasticsearch<br/>Advanced Search]
    end

    subgraph "Database Cluster"
        Master[(MySQL Master)]
        Slave1[(MySQL Slave 1<br/>Read Replica)]
        Slave2[(MySQL Slave 2<br/>Read Replica)]
    end

    subgraph "Storage"
        NAS[NAS/SAN<br/>File Storage]
        CDN[CDN<br/>Static Assets]
        Backup[Backup Storage<br/>S3/Glacier]
    end

    LB --> App1
    LB --> App2
    LB --> App3

    App1 --> Cache
    App2 --> Cache
    App3 --> Cache

    App1 --> Queue
    App2 --> Queue
    App3 --> Queue

    App1 --> Search
    App2 --> Search
    App3 --> Search

    App1 --> Master
    App2 --> Master
    App3 --> Slave1
    App3 --> Slave2

    App1 --> NAS
    App2 --> NAS
    App3 --> NAS

    NAS --> CDN
    NAS --> Backup

    style Load fill:#e3f2fd
    style Application fill:#f3e5f5
    style Database fill:#e8f5e8
    style Storage fill:#fff3e0
```

## Security Architecture Diagram

```mermaid
graph TB
    subgraph "Network Security"
        Firewall[Firewall<br/>WAF Protection]
        IDS[Intrusion Detection<br/>System]
        SSL[SSL/TLS<br/>Encryption]
        VPN[VPN<br/>Remote Access]
    end

    subgraph "Application Security"
        Auth[JWT Authentication<br/>Token-based]
        AuthZ[Role-Based Authorization<br/>RBAC]
        Input[Input Validation<br/>Sanitization]
        CORS[CORS Configuration<br/>Cross-Origin]
    end

    subgraph "Data Security"
        Encrypt[Data Encryption<br/>At Rest/Transit]
        Audit[Audit Logging<br/>User Actions]
        Backup[Encrypted Backups<br/>Secure Storage]
        Masking[Data Masking<br/>PII Protection]
    end

    subgraph "Infrastructure Security"
        IAM[Identity & Access<br/>Management]
        Monitoring[Security Monitoring<br/>SIEM Integration]
        Patching[Automated Patching<br/>Vulnerability Mgmt]
        Config[Configuration Mgmt<br/>Infrastructure as Code]
    end

    Firewall --> IDS
    IDS --> SSL
    SSL --> VPN

    Auth --> AuthZ
    AuthZ --> Input
    Input --> CORS

    Encrypt --> Audit
    Audit --> Backup
    Backup --> Masking

    IAM --> Monitoring
    Monitoring --> Patching
    Patching --> Config

    style Network fill:#ffebee
    style Application fill:#fff3e0
    style Data fill:#e8f5e8
    style Infrastructure fill:#e3f2fd
```

## CI/CD Pipeline Architecture

```mermaid
graph LR
    subgraph "Development"
        Git[Git Repository<br/>Version Control]
        DevEnv[Development<br/>Environment]
    end

    subgraph "CI Pipeline"
        Build[Build Stage<br/>Maven Compile]
        Test[Test Stage<br/>Unit Tests<br/>Integration Tests]
        Security[Security Scan<br/>SAST/DAST]
        Quality[Code Quality<br/>SonarQube]
    end

    subgraph "CD Pipeline"
        Staging[Staging Deployment<br/>Automated]
        UAT[UAT Environment<br/>User Acceptance]
        Production[Production Deployment<br/>Blue-Green]
    end

    subgraph "Monitoring"
        Health[Health Checks<br/>Application Status]
        Metrics[Performance Metrics<br/>Response Times]
        Logs[Centralized Logging<br/>ELK Stack]
        Alerts[Alerting<br/>PagerDuty/Slack]
    end

    Git --> Build
    Build --> Test
    Test --> Security
    Security --> Quality
    Quality --> Staging
    Staging --> UAT
    UAT --> Production

    Production --> Health
    Production --> Metrics
    Production --> Logs
    Logs --> Alerts

    style Development fill:#e3f2fd
    style CI fill:#e8f5e8
    style CD fill:#fff3e0
    style Monitoring fill:#fce4ec
```

## Instructions for Generating Images

To convert these Mermaid diagrams to images, you can:

1. **Online Tools:**
   - Use [Mermaid Live Editor](https://mermaid.live/)
   - Copy and paste each diagram code
   - Export as PNG/SVG

2. **VS Code Extensions:**
   - Install "Mermaid Preview" extension
   - Open this markdown file
   - Preview and export diagrams

3. **Command Line:**
   ```bash
   # Using mmdc (Mermaid CLI)
   npm install -g @mermaid-js/mermaid-cli
   mmdc -i architecture-diagram.md -o architecture-diagram.png
   ```

4. **Documentation Tools:**
   - GitBook, GitLab, or GitHub can render Mermaid diagrams
   - Confluence with Mermaid plugin
   - Draw.io can import Mermaid syntax

Each diagram provides a different perspective on the system architecture, from high-level overview to detailed component interactions and deployment considerations.