# Sistema de Control de Comedor Universitario
Java (compatible con 8+), con persistencia en NeoDatis 1.9.

## Ejecutar
- Eclipse: File > Import > Existing Projects into Workspace; ejecutar `comedor.ComedorUniversitario`. Pruebas: `ComedorUniversitario` > Run As > JUnit Test.

Los datos se guardan en `comedor.neodatis`.

## Documentación
El informe se entrega aparte (Informe_Comedor.docx). Javadoc: `javadoc -encoding UTF-8 -cp "lib/*" -d docs/api -sourcepath src -subpackages comedor`

## Librerías de terceros
NeoDatis ODB (LGPL), JUnit 4 (EPL), Hamcrest (BSD).
