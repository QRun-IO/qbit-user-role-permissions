# qbit-user-role-permissions

Role-based access control for QQQ applications.

**For:** QQQ developers who need to restrict what users can see and do based on their assigned roles  
**Status:** Stable

## Why This Exists

Most business applications need access control. Without it, every user sees everything and can do anything. Building RBAC from scratch means creating tables, writing permission checks, building admin UIs, and wiring it all together.

This QBit provides a complete RBAC system that integrates directly with QQQ's security layer. Define roles, assign permissions, and QQQ enforces them automatically across entities, processes, and dashboard screens.

## Features

- **Role Management** - Create roles with hierarchical inheritance
- **Entity Permissions** - Control read, insert, update, delete per entity per role
- **Field-Level Security** - Hide or make specific fields read-only by role
- **Process Permissions** - Restrict which roles can execute which processes
- **Record-Level Filtering** - Apply automatic filters so users only see their own data
- **Dashboard Integration** - Navigation and screens respect permissions automatically

## Quick Start

### Prerequisites

- QQQ application using the 4.3.0-RC.1 candidate
- Database backend configured

### Installation

Add to your `pom.xml`:

```xml
<dependency>
    <groupId>com.kingsrook.qbits</groupId>
    <artifactId>qbit-user-role-permissions</artifactId>
    <version>0.34.0-RC.1</version>
</dependency>
```

### Register the QBit

For a host that uses the QBit's user table, supply the backend name and apply the host's table mapping. The host provisions the physical schema.

```java
qInstance.withEnforcePermissionsInCoreActions(true);
UserRolePermissionsQBitConfig config = new UserRolePermissionsQBitConfig()
   .withUserTableConfig(ProvidedOrSuppliedTableConfig.provideTableUsingBackendNamed("rdbms"))
   .withTableMetaDataCustomizer((instance, table) ->
   {
      table.setBackendName("rdbms");
      table.setBackendDetails(new RDBMSTableBackendDetails()
         .withTableName(QInstanceEnricher.inferBackendName(table.getName())));
      QInstanceEnricher.setInferredFieldBackendNames(table);
      return (table);
   });

new UserRolePermissionsQBitProducer()
   .withUserRolePermissionsQBitConfig(config)
   .produce(qInstance);
```

### Permission changes and revocation

`PermissionManager` caches grants and memberships for up to 60 seconds per `QInstance`. Lookups return independent sets. Changes through QQQ assignment actions invalidate the affected users. Changes to role grants or permission names clear the application's effective grants. A full `flushAllCache()` clears all three caches across applications in the current JVM.

Other JVMs and direct database writes do not trigger these callbacks. For immediate revocation, invalidate caches on each host after commit and revoke or refresh any session that already contains the grants. A cache flush alone cannot withdraw a previously issued token.

### Define Roles

```java
new QRoleMetaData()
    .withName("admin")
    .withLabel("Administrator")
    .withPermissions(QPermission.allTablesFullAccess());

new QRoleMetaData()
    .withName("viewer")
    .withLabel("Read Only")
    .withPermissions(QPermission.allTablesReadOnly());
```

## Usage

### Entity Permissions

```java
// Full access to orders, read-only for customers
new QRoleMetaData()
    .withName("sales")
    .withPermission("order", QPermission.fullAccess())
    .withPermission("customer", QPermission.readOnly());
```

### Field-Level Restrictions

```java
// Hide salary field from non-HR roles
new QFieldPermission()
    .withTable("employee")
    .withField("salary")
    .withRoles("hr", "admin")  // Only these roles can see it
    .withOthersCanRead(false);
```

### Record-Level Filtering

```java
// Users only see their own records
new QRecordSecurityLock()
    .withTable("order")
    .withFieldName("createdByUserId")
    .withLockType(RecordSecurityLock.LockType.READ_AND_WRITE);
```

### Process Permissions

```java
// Only admins can run data import
new QProcessMetaData()
    .withName("dataImport")
    .withPermissionRoles("admin");
```

## Configuration

Use `UserRolePermissionsQBitConfig.withUserTableConfig` to choose between a provided user table and a host-supplied one. Use `withTableMetaDataCustomizer` to configure physical table mappings. Assignments use the `UserRoleInt`, `UserPermissionInt` and `RolePermissionInt` entities.

## Project Status

Stable and production-ready. Used across multiple QQQ deployments.

### Roadmap

- Permission caching improvements
- Audit logging for permission changes
- UI for permission matrix editing

## Contributing

1. Fork the repository
2. Create a feature branch
3. Run tests: `mvn clean verify`
4. Submit a pull request

## License

Apache-2.0 - See [LICENSE](LICENSE) and [NOTICE](NOTICE).

## Build, install and use the QQQ 4.3 candidate

Use Java 21. Make sure Maven can resolve QQQ 4.3.0-RC.1, qbit-build-parent 3.0.0-RC.1 and any required sibling QBits.
Run `mvn -B install` from the repository root to test and install the candidate locally.
Add `com.kingsrook.qbits:qbit-user-role-permissions:0.34.0-RC.1` to a test application. The entry point is `com.kingsrook.qbits.userrolepermissions.UserRolePermissionsQBitProducer`.

The release target is the Product tier of KofTwentyTwo standards 1.2.1. Certification is pending.
See [contribution guidelines](CONTRIBUTING.md) and [security reporting and support](SECURITY.md).
