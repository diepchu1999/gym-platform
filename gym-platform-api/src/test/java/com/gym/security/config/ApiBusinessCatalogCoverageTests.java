package com.gym.security.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class ApiBusinessCatalogCoverageTests {
    private static final Pattern DOCUMENTED_ENDPOINT = Pattern.compile(
            "^\\|\\s*`(GET|POST|PUT|PATCH|DELETE)\\s+([^`]+)`\\s*\\|"
    );
    private static final List<String> CATALOG_FILES = List.of(
            "01-reception.md",
            "02-booking-and-classes.md",
            "03-sales-and-inventory.md",
            "04-customer-care.md",
            "05-payment-and-recovery.md",
            "06-equipment-and-maintenance.md",
            "07-system-administration.md",
            "08-member-api.md",
            "09-payment-callback.md"
    );

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Test
    void everyProductionApiEndpointMustAppearExactlyOnceInTheVietnameseBusinessCatalog() throws IOException {
        Path catalogDirectory = resolveCatalogDirectory();
        Map<EndpointKey, List<String>> documentedLocations = requireDocumentedEndpoints(catalogDirectory);

        List<String> duplicateRows = documentedLocations.entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1)
                .map(entry -> entry.getKey() + " documented at " + String.join(", ", entry.getValue()))
                .sorted()
                .toList();

        Map<EndpointKey, String> productionEndpoints = readProductionEndpoints();
        Set<EndpointKey> undocumented = new TreeSet<>(productionEndpoints.keySet());
        undocumented.removeAll(documentedLocations.keySet());

        Set<EndpointKey> stale = new TreeSet<>(documentedLocations.keySet());
        stale.removeAll(productionEndpoints.keySet());

        List<String> violations = new ArrayList<>();
        if (!duplicateRows.isEmpty()) {
            violations.add("DUPLICATE DOCUMENTATION ROWS:\n- " + String.join("\n- ", duplicateRows));
        }
        if (!undocumented.isEmpty()) {
            List<String> rows = undocumented.stream()
                    .map(endpoint -> endpoint + " -> add to " + productionEndpoints.get(endpoint))
                    .toList();
            violations.add("UNDOCUMENTED PRODUCTION ENDPOINTS:\n- " + String.join("\n- ", rows));
        }
        if (!stale.isEmpty()) {
            List<String> rows = stale.stream()
                    .map(endpoint -> endpoint + " documented at "
                            + String.join(", ", documentedLocations.get(endpoint)))
                    .toList();
            violations.add("STALE DOCUMENTED ENDPOINTS:\n- " + String.join("\n- ", rows));
        }

        assertTrue(
                violations.isEmpty(),
                () -> "Vietnamese API business catalog is out of sync with Spring mappings.\n\n"
                        + String.join("\n\n", violations)
        );
    }

    @Test
    void missingCatalogMustFailClosed(@TempDir Path temporaryDirectory) {
        AssertionError error = assertThrows(
                AssertionError.class,
                () -> requireDocumentedEndpoints(temporaryDirectory.resolve("missing-api-catalog"))
        );
        assertTrue(error.getMessage().contains("Required API catalog file is missing"));
    }

    @Test
    void catalogWithoutAnyApiRowsMustFailClosed(@TempDir Path temporaryDirectory) throws IOException {
        for (String fileName : CATALOG_FILES) {
            Files.writeString(temporaryDirectory.resolve(fileName), "# Empty catalog\n");
        }
        AssertionError error = assertThrows(
                AssertionError.class,
                () -> requireDocumentedEndpoints(temporaryDirectory)
        );
        assertTrue(error.getMessage().contains("No API rows were parsed"));
    }

    private Map<EndpointKey, String> readProductionEndpoints() {
        Map<EndpointKey, String> endpoints = new TreeMap<>();
        handlerMapping.getHandlerMethods().forEach((mapping, handler) -> {
            if (isTestOnlyController(handler)) {
                return;
            }
            for (String path : mapping.getPatternValues()) {
                if (!path.startsWith("/api/")) {
                    continue;
                }
                Set<RequestMethod> methods = mapping.getMethodsCondition().getMethods();
                if (methods.isEmpty()) {
                    throw new AssertionError("Production API mapping must declare an HTTP method: " + path
                            + " handled by " + handler);
                }
                for (RequestMethod method : methods) {
                    EndpointKey endpoint = new EndpointKey(method.name(), path);
                    String previous = endpoints.put(endpoint, suggestedCatalogFile(handler, path));
                    if (previous != null) {
                        throw new AssertionError("Duplicate production API mapping: " + endpoint);
                    }
                }
            }
        });
        return endpoints;
    }

    private static boolean isTestOnlyController(HandlerMethod handler) {
        return handler.getBeanType().getName().contains("SecurityProbeController");
    }

    private static Map<EndpointKey, List<String>> readDocumentedEndpoints(Path catalogDirectory)
            throws IOException {
        Map<EndpointKey, List<String>> endpoints = new LinkedHashMap<>();
        for (String fileName : CATALOG_FILES) {
            Path file = catalogDirectory.resolve(fileName);
            if (!Files.isRegularFile(file)) {
                throw new AssertionError("Required API catalog file is missing: " + file);
            }
            List<String> lines = Files.readAllLines(file);
            for (int index = 0; index < lines.size(); index++) {
                Matcher matcher = DOCUMENTED_ENDPOINT.matcher(lines.get(index));
                if (!matcher.find()) {
                    continue;
                }
                EndpointKey endpoint = new EndpointKey(matcher.group(1), matcher.group(2).trim());
                endpoints.computeIfAbsent(endpoint, ignored -> new ArrayList<>())
                        .add(file.getFileName() + ":" + (index + 1));
            }
        }
        return endpoints;
    }

    private static Map<EndpointKey, List<String>> requireDocumentedEndpoints(Path catalogDirectory)
            throws IOException {
        Map<EndpointKey, List<String>> endpoints = readDocumentedEndpoints(catalogDirectory);
        if (endpoints.isEmpty()) {
            throw new AssertionError("No API rows were parsed from " + catalogDirectory
                    + ". Expected rows such as: | `GET /api/v1/admin/members` | ... |");
        }
        return endpoints;
    }

    private static Path resolveCatalogDirectory() {
        Path start = Path.of("").toAbsolutePath().normalize();
        for (Path candidate = start; candidate != null; candidate = candidate.getParent()) {
            Path catalog = candidate.resolve("gym-platform-docs/vi/api");
            if (Files.isDirectory(catalog)) {
                return catalog;
            }
        }
        throw new AssertionError("Cannot find gym-platform-docs/vi/api from working directory " + start
                + ". The API coverage test must fail closed when documentation is unavailable.");
    }

    private static String suggestedCatalogFile(HandlerMethod handler, String path) {
        if (path.startsWith("/api/v1/me/") || path.startsWith("/api/v1/client/")) {
            return "08-member-api.md";
        }
        if (path.startsWith("/api/v1/payments/callback/")) {
            return "09-payment-callback.md";
        }

        String controller = handler.getBeanType().getSimpleName();
        if (Set.of(
                "AdminMemberController",
                "AdminKycRequestController",
                "AdminStudentVerificationController",
                "AdminTrialController",
                "AdminMembershipController",
                "AdminCheckinController",
                "CheckinQrTokenController",
                "AdminMemberGroupClassEntitlementController"
        ).contains(controller)) {
            return "01-reception.md";
        }
        if (Set.of(
                "AdminBookingController",
                "AdminGroupClassController",
                "AdminPtBookingController",
                "AdminPtController",
                "AdminPtTierController",
                "AdminPrivateRoomController",
                "AdminPrivateRoomBookingController",
                "AdminMassageController",
                "AdminMassageBookingController"
        ).contains(controller)) {
            return "02-booking-and-classes.md";
        }
        if (Set.of(
                "AdminInventoryController",
                "AdminPackagePlanController",
                "AdminCustomerOrderController",
                "AdminCouponController"
        ).contains(controller)) {
            return "03-sales-and-inventory.md";
        }
        if (Set.of(
                "AdminCrmController",
                "AdminRatingController",
                "AdminNotificationController"
        ).contains(controller)) {
            return "04-customer-care.md";
        }
        if (Set.of(
                "AdminPaymentController",
                "AdminContractController",
                "AdminInstallmentController",
                "AdminServiceRecoveryController"
        ).contains(controller)) {
            return "05-payment-and-recovery.md";
        }
        if (controller.equals("AdminEquipmentController")) {
            return "06-equipment-and-maintenance.md";
        }
        if (Set.of(
                "AdminBranchController",
                "AdminStaffController",
                "AdminAuditController",
                "AdminOutboxEventController",
                "MeController"
        ).contains(controller)) {
            return "07-system-administration.md";
        }
        throw new AssertionError("No API catalog area is configured for " + handler + " at " + path
                + ". Assign the endpoint to exactly one business catalog file.");
    }

    private record EndpointKey(String method, String path) implements Comparable<EndpointKey> {
        private EndpointKey {
            method = method.trim();
            path = path.trim();
        }

        @Override
        public int compareTo(EndpointKey other) {
            int pathComparison = path.compareTo(other.path);
            return pathComparison != 0 ? pathComparison : method.compareTo(other.method);
        }

        @Override
        public String toString() {
            return method + " " + path;
        }
    }
}
