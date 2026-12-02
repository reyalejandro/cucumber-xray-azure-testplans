# Cucumber con resultados en Jira Xray y Azure DevOps Test Plans

Maqueta de la Factory DevOps de Tsoft: pruebas de interfaz con Selenium y Cucumber, ejecutadas con Gradle desde Jenkins, que publican sus resultados en **dos** herramientas de gestión de pruebas por API: Jira Xray Cloud y **Azure DevOps Test Plans**.

> **Repositorio histórico, archivado.** Los escenarios apuntaban al sitio de un banco cliente y se volvieron genéricos (`banco.example.com`), así que ya no son ejecutables. La suite viva, que corre en contenedores contra un banco de demostración, está en [regresion-banca-cucumber](https://github.com/reyalejandro/regresion-banca-cucumber). Lo que vale de este repo es la integración con Azure Test Plans.

> **English summary.** Archived Tsoft mock-up: Cucumber + Selenium run with Gradle from a parameterized Jenkins pipeline, importing results into Jira Xray Cloud and updating test-case outcomes in Azure DevOps Test Plans through its REST API (`AzureResults.java`). Scenarios targeted a client site and were made generic, so they are no longer runnable; the live suite is in `regresion-banca-cucumber`.

## Flujo

```mermaid
flowchart LR
  J["Jenkins<br/>parámetro tag"] --> G["Gradle<br/>runWithCucumber"]
  G --> C["results/Cucumber.json"]
  C --> X["tokenXray.sh<br/>Xray Cloud API"]
  C --> A["AzureResults.java<br/>Azure DevOps REST API"]
  A --> P1["1. plan y suite del caso"]
  P1 --> P2["2. punto de prueba"]
  P2 --> P3["3. resultado: passed / failed"]
```

## Azure Test Plans paso a paso ([`AzureResults.java`](src/test/java/util/AzureResults.java))

1. Lee `results/Cucumber.json` con Gson.
2. Para cada escenario, el resultado es `passed` sólo si pasaron todos sus pasos.
3. Toma el ID del caso de prueba de Azure de la etiqueta `@TC:<id>` del escenario.
4. Con la API REST de Azure DevOps (versión 7.0) busca en qué plan y suite está ese caso, obtiene su **punto de prueba** y actualiza el resultado.
5. La autenticación es un Personal Access Token en Basic auth. Organización, proyecto y token se leen de variables de entorno (`AZURE_DEVOPS_ORG`, `AZURE_DEVOPS_PROJECT`, `AZURE_DEVOPS_PAT`).

## Qué muestra

- Integración de la CI con **dos** sistemas de gestión de pruebas por API.
- El modelo de Azure Test Plans: plan, suite, caso y punto de prueba.
- Trazabilidad entre el escenario automatizado y el caso documentado, mediante etiquetas.

## Qué cambiaría hoy

- El código original tenía el token escrito en la clase. Se reescribió el historial y las credenciales se sacaron de los archivos actuales: el token de Azure DevOps se lee de variables de entorno, y `tokenXray.sh` lee las credenciales de Xray de un archivo local `infra/cloud_auth.json` que no está en el repo. En Jenkins se inyectarían con `withCredentials`.
- Cuatro llamadas por escenario: hoy pediría todos los puntos del plan una sola vez y actualizaría en lote.
- La clase duplica el armado del header de autenticación en cada método: iría en un cliente HTTP compartido, con reintentos.
