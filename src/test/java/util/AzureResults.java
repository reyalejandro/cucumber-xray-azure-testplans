package util;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AzureResults {

    private static final String YOUR_PERSONAL_ACCESS_TOKEN = System.getenv("AZURE_DEVOPS_PAT");
    private static final String ORGANIZATION = System.getenv("AZURE_DEVOPS_ORG");
    private static final String PROJECT = System.getenv("AZURE_DEVOPS_PROJECT");

    private static class Feature {
        String name;
        List<Element> elements;
    }

    private static class Element {
        String name;
        String type;
        List<Step> steps;
        List<Tag> tags;
    }

    private static class Step {
        Result result;
    }

    private static class Result {
        String status;
    }

    private static class Tag {
        String name;
    }

    public static void main(String[] args) {
        AzureResults processor = new AzureResults();
        processor.processResults("results/Cucumber.json");
    }

    public void processResults(String filePath) {
        String content;
        try {
            content = new String(Files.readAllBytes(Paths.get(filePath)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Error al leer el archivo: " + e.getMessage());
            return;
        }

        Gson gson = new Gson();
        Type featureListType = new TypeToken<List<Feature>>(){}.getType();
        List<Feature> features = gson.fromJson(content, featureListType);

        if (!features.isEmpty()) {
            Feature feature = features.get(0);
            Pattern pattern = Pattern.compile("^@TC:(\\d+)$");

            for (Element element : feature.elements) {
                if (!"background".equals(element.type)) {
                    String cucumberScenarioName = element.name;
                    String testOutcome = "";
                    for (Step step : element.steps) {
                        testOutcome = step.result.status;
                        if (!"passed".equals(testOutcome)) {
                            break;
                        }
                    }

                    String testCaseId = null;
                    for (Tag tag : element.tags) {
                        Matcher matcher = pattern.matcher(tag.name);
                        if (matcher.matches()) {
                            testCaseId = matcher.group(1);
                            break;
                        }
                    }

                    System.out.printf("Escenario: %s, Resultado: %s, ID del caso de prueba: %s%n", cucumberScenarioName, testOutcome, testCaseId);

                    if (testCaseId != null) {
                        String[] testPlanAndSuiteId = getTestPlanAndSuiteId(ORGANIZATION, PROJECT, testCaseId);
                        if(testPlanAndSuiteId != null) {
                            updateTestCase(ORGANIZATION, PROJECT, testPlanAndSuiteId[0], testPlanAndSuiteId[1], testCaseId, testOutcome);
                        }
                    }
                }
            }
        }
    }

    public String[] getTestPlanAndSuiteId(String organization, String project, String testCaseId) {
        try {
            URL url = new URL("https://dev.azure.com/" + organization + "/" + project + "/_apis/testplan/plans?api-version=7.0");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();

            // Autenticación
            String auth = YOUR_PERSONAL_ACCESS_TOKEN + ":";
            byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
            String authHeaderValue = "Basic " + new String(encodedAuth);
            conn.setRequestProperty("Authorization", authHeaderValue);

            conn.setRequestMethod("GET");
            conn.connect();
            int responsecode = conn.getResponseCode();

            if(responsecode != 200)
                throw new RuntimeException("HttpResponseCode: " +responsecode);
            else {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String inputLine;
                StringBuffer content = new StringBuffer();
                while ((inputLine = in.readLine()) != null) {
                    content.append(inputLine);
                }

                // cierra las conexiones
                in.close();
                conn.disconnect();

                // Analiza la respuesta
                JsonElement jsonElement = JsonParser.parseString(content.toString());
                JsonObject jsonObject = jsonElement.getAsJsonObject();

                // Recorre los planes de prueba
                for (JsonElement planElement : jsonObject.get("value").getAsJsonArray()) {
                    JsonObject planObject = planElement.getAsJsonObject();
                    String testPlanId = planObject.get("id").getAsString();

                    // Obtiene las suites de prueba para este plan de prueba
                    URL url2 = new URL("https://dev.azure.com/" + organization + "/" + project + "/_apis/testplan/Plans/" + testPlanId + "/suites?api-version=7.0");

                    HttpURLConnection conn2 = (HttpURLConnection) url2.openConnection();

                    // Autenticación
                    String auth2 = YOUR_PERSONAL_ACCESS_TOKEN + ":";
                    byte[] encodedAuth2 = Base64.getEncoder().encode(auth2.getBytes(StandardCharsets.UTF_8));
                    String authHeaderValue2 = "Basic " + new String(encodedAuth2);
                    conn2.setRequestProperty("Authorization", authHeaderValue2);

                    conn2.setRequestMethod("GET");
                    conn2.connect();
                    int responsecode2 = conn2.getResponseCode();

                    if(responsecode2 != 200)
                        throw new RuntimeException("HttpResponseCode: " +responsecode2);
                    else {
                        in = new BufferedReader(new InputStreamReader(conn2.getInputStream()));
                        content = new StringBuffer();
                        while ((inputLine = in.readLine()) != null) {
                            content.append(inputLine);
                        }

                        // cierra las conexiones
                        in.close();
                        conn2.disconnect();

                        // Analiza la respuesta
                        jsonElement = JsonParser.parseString(content.toString());
                        jsonObject = jsonElement.getAsJsonObject();

                        // Recorre las suites de prueba
                        for (JsonElement suiteElement : jsonObject.get("value").getAsJsonArray()) {
                            JsonObject suiteObject = suiteElement.getAsJsonObject();
                            String testSuiteId = suiteObject.get("id").getAsString();

                            // Obtiene los casos de prueba para esta suite de prueba
                            URL url3 = new URL("https://dev.azure.com/" + organization + "/" + project + "/_apis/testplan/Plans/" + testPlanId + "/Suites/" + testSuiteId + "/Testcase?api-version=7.0");

                            HttpURLConnection conn3 = (HttpURLConnection) url3.openConnection();

                            // Autenticación
                            String auth3 = YOUR_PERSONAL_ACCESS_TOKEN + ":";
                            byte[] encodedAuth3 = Base64.getEncoder().encode(auth3.getBytes(StandardCharsets.UTF_8));
                            String authHeaderValue3 = "Basic " + new String(encodedAuth3);
                            conn3.setRequestProperty("Authorization", authHeaderValue3);

                            conn3.setRequestMethod("GET");
                            conn3.connect();
                            int responsecode3 = conn3.getResponseCode();

                            if(responsecode3 != 200)
                                throw new RuntimeException("HttpResponseCode: " +responsecode3);
                            else {
                                in = new BufferedReader(new InputStreamReader(conn3.getInputStream()));
                                content = new StringBuffer();
                                while ((inputLine = in.readLine()) != null) {
                                    content.append(inputLine);
                                }

                                // cierra las conexiones
                                in.close();
                                conn3.disconnect();

                                // Analiza la respuesta
                                jsonElement = JsonParser.parseString(content.toString());
                                jsonObject = jsonElement.getAsJsonObject();

                                // Recorre los casos de prueba
                                for (JsonElement testcaseElement : jsonObject.get("value").getAsJsonArray()) {
                                    JsonObject testcaseObject = testcaseElement.getAsJsonObject();
                                    String foundTestCaseId = testcaseObject.getAsJsonObject("workItem").get("id").getAsString();


                                    if (testCaseId.equals(foundTestCaseId)) {
                                        return new String[]{testPlanId, testSuiteId};
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    public String getTestCasePoints(String organization, String project, String testCaseId) {
        try {
            // Crea la URL para la API de Azure
            URL url = new URL("https://dev.azure.com/" + organization + "/" + project + "/_apis/test/points?api-version=7.0");

            // Abre la conexión
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();

            // Autenticación
            String auth = YOUR_PERSONAL_ACCESS_TOKEN + ":";
            byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
            String authHeaderValue = "Basic " + new String(encodedAuth);
            conn.setRequestProperty("Authorization", authHeaderValue);

            // Configura la petición como POST
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; utf-8");

            // Construye el cuerpo del mensaje JSON
            String messageBody = "{\"PointsFilter\":{\"TestcaseIds\":[" + testCaseId + "]}}";

            // Envía la petición
            conn.setDoOutput(true);
            OutputStream os = conn.getOutputStream();
            os.write(messageBody.getBytes(StandardCharsets.UTF_8));
            os.close();

            // Maneja la respuesta
            int responseCode = conn.getResponseCode();
            if(responseCode != 200) {
                System.out.printf("Failed to get test case points for test case %s. Response code: %d%n", testCaseId, responseCode);
                return null;
            }
            else {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String inputLine;
                StringBuilder content = new StringBuilder();
                while ((inputLine = in.readLine()) != null) {
                    content.append(inputLine);
                }

                // cierra las conexiones
                in.close();
                conn.disconnect();

                // Analiza la respuesta JSON
                JsonObject jsonObject = JsonParser.parseString(content.toString()).getAsJsonObject();
                JsonArray pointsArray = jsonObject.get("points").getAsJsonArray();

                // Obtiene el ID del primer punto de prueba
                if (pointsArray.size() > 0) {
                    JsonObject pointObject = pointsArray.get(0).getAsJsonObject();
                    return pointObject.get("id").getAsString();
                }

                return null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }




    public void updateTestCase(String organization, String project, String testPlanId, String testSuiteId, String testCaseId, String testOutcome) {
        try {
           String pointId = getTestCasePoints(organization,project,testCaseId);
            // Crea la URL para la API de Azure
            URL url = new URL("https://dev.azure.com/" + organization + "/"
                    + project + "/_apis/test/Plans/" + testPlanId
                    + "/Suites/" + testSuiteId + "/points/" + pointId + "?api-version=7.0");

            // Abre la conexión
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();

            // Autenticación
            String auth = YOUR_PERSONAL_ACCESS_TOKEN + ":";
            byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
            String authHeaderValue = "Basic " + new String(encodedAuth);
            conn.setRequestProperty("Authorization", authHeaderValue);

            // Configura la petición como PATCH
            conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; utf-8");
            // Construye el cuerpo del mensaje JSON
            String outcome = "Passed".equalsIgnoreCase(testOutcome) ? "Passed" : "Failed";
            String messageBody = String.format("{\"outcome\":\"%s\"}", outcome);

            // Envía la petición
            conn.setDoOutput(true);
            OutputStream os = conn.getOutputStream();
            os.write(messageBody.getBytes(StandardCharsets.UTF_8));
            os.close();

            // Maneja la respuesta
            int responseCode = conn.getResponseCode();
            if(responseCode != 200) {
                System.out.printf("Failed to update test case %s. Response code: %d%n", testCaseId, responseCode);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


}

