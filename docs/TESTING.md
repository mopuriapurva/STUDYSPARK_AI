# StudySpark Testing Documentation

## 1. Automated Backend Integration Tests
Run the Spring Boot integration suite (tests Flyway SQLite migration, JWT signup/login, Subjects, Tasks, Notes, Focus Tree, Analytics Dashboard, and AI configuration error handling):
```bash
cd backend
mvn test
```

## 2. React Web Build & Type Check
Verify TypeScript types and Vite production bundle:
```bash
cd web
npm run build
```

## 3. Flutter Mobile Static Analysis & Widget Tests
```bash
cd mobile
flutter analyze
flutter test
```

## 4. Cross-Client Consistency Verification (Mobile ↔ Web)
1. Start the Spring Boot backend (`cd backend && mvn spring-boot:run`).
2. Sign up or log in on the React Web app (`http://localhost:5173`) with an account.
3. Create a Task, Note, Subject, or complete a Focus Session on Web.
4. Log in with the exact same credentials on the Flutter Mobile app.
5. Verify all created Tasks, Notes, Subjects, XP points, and Focus Garden trees appear identically on Mobile, and vice versa.
