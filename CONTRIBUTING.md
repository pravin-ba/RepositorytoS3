# Contributing to GitHub Repository to S3 Backup Service

Thank you for your interest in contributing to this project! This document provides guidelines and information for contributors.

## 🤝 How to Contribute

### Reporting Issues

Before creating an issue, please:

1. **Search existing issues** to see if your problem has already been reported
2. **Check the documentation** in the README.md file
3. **Provide detailed information** including:
   - Steps to reproduce the issue
   - Expected vs actual behavior
   - Environment details (OS, Java version, AWS region, etc.)
   - Error messages and logs

### Feature Requests

We welcome feature requests! Please:

1. **Describe the feature** clearly and concisely
2. **Explain the use case** and why it would be valuable
3. **Consider implementation** - is it feasible with the current architecture?

### Code Contributions

#### Prerequisites

- Java 17 JDK
- Maven 3.6+
- Node.js 18+ and npm
- AWS CLI configured
- Basic knowledge of AWS CDK and Lambda

#### Development Setup

1. **Fork and clone** the repository
2. **Install dependencies**:
   ```bash
   npm install
   cd lambda && mvn install
   ```
3. **Set up your development environment** with your preferred IDE

#### Coding Standards

- **Java**: Follow standard Java conventions
- **TypeScript**: Use ESLint and Prettier configurations
- **Comments**: Add meaningful comments for complex logic
- **Tests**: Write unit tests for new functionality
- **Documentation**: Update README.md for new features

#### Testing

Before submitting a pull request:

1. **Run unit tests**:
   ```bash
   cd lambda && mvn test
   ```
2. **Test locally** (if possible):
   ```bash
   npx cdk synth  # Validate CDK
   ```
3. **Manual testing** with sample webhook payloads

#### Pull Request Process

1. **Create a feature branch** from `main`
2. **Make your changes** following the coding standards
3. **Add tests** for new functionality
4. **Update documentation** if needed
5. **Submit a pull request** with:
   - Clear description of changes
   - Link to related issues
   - Screenshots (if UI changes)

### Review Process

- All pull requests require review
- We aim to review within 48 hours
- Maintainers may request changes
- Once approved, maintainers will merge

## 🏗️ Project Structure

```
RepositorytoS3/
├── lib/                          # CDK infrastructure code
├── lambda/                       # Java Lambda function
│   ├── src/main/java/           # Main Java source
│   ├── src/test/java/           # Test source
│   └── pom.xml                  # Maven configuration
├── bin/                         # CDK app entry point
├── test/                        # CDK tests
└── docs/                        # Additional documentation
```

## 🧪 Testing Guidelines

### Unit Tests

- **Coverage**: Aim for >80% code coverage
- **Mocking**: Use Mockito for external dependencies
- **Naming**: Use descriptive test method names
- **Isolation**: Each test should be independent

### Integration Tests

- Test the complete flow from webhook to S3
- Use test AWS resources when possible
- Clean up test data after tests

## 📝 Documentation

### Code Documentation

- **Java**: Use Javadoc for public methods
- **TypeScript**: Use JSDoc comments
- **README**: Keep updated with new features

### Architecture Documentation

- Update architecture diagrams when needed
- Document design decisions in comments
- Keep deployment instructions current

## 🚀 Deployment

### Development

```bash
npx cdk deploy
```

### Production

```bash
npx cdk deploy --require-approval never
```

## 🐛 Bug Reports

When reporting bugs, please include:

1. **Environment**:
   - OS and version
   - Java version
   - Node.js version
   - AWS region

2. **Steps to reproduce**:
   - Detailed step-by-step instructions
   - Sample webhook payload (if applicable)

3. **Expected vs actual behavior**:
   - What you expected to happen
   - What actually happened

4. **Logs and errors**:
   - CloudWatch logs
   - Console output
   - Error messages

## 📞 Getting Help

- **Issues**: Create an issue for bugs or feature requests
- **Discussions**: Use GitHub Discussions for questions
- **Documentation**: Check README.md and inline comments

## 🙏 Recognition

Contributors will be recognized in:
- README.md contributors section
- Release notes
- GitHub contributors page

Thank you for contributing to this project! 🎉 