# GradleMCP 1.8.9

### Acerca de
GradleMCP 1.8.9 es una versión actualizada del MCP original que usa Gradle como gestor de dependencias y build-tools.
<br>Listo para usar con Kotlin

### Configurar Workspace
1. Clona el repositorio
2. Especificar el "Project SDK" a **Java 8**

### Exportar .jar
Para exportar un archivo .jar, solamente debes ejecutar el comando `gradlew jar`.
<br>También puedes usar el menú de Gradle de IntelliJ *en el lateral derecho*.
<br>Una vez termine el proceso, el archivo estará en la carpeta `build/libs`.
<br>No hay necesidad de eliminar MANIFEST del .jar resultante.
<br><br>Otra forma de exportar tu cliente completo es ejecutando el comando `gradlew buildVersion`.
<br>También puedes usar el menú de Gradle de IntelliJ *en el lateral derecho*.
<br>Este comando generará el .jar correspondiente + el archivo .json de la versión en una carpeta lista para copiar a tu .minecraft
<br>La carpeta resultante se generará en la carpeta `build/version`

### Ejecución
Para ejecutar y probar tu cliente, solamente debes ejecutar el comando `gradlew runClient`.
<br>También puedes usar el menú de Gradle de IntelliJ *en el lateral derecho*.

### OptiFine
Tutorial próximamente