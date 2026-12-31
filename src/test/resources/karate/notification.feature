Feature: Notification microservice DLQ and internal service key authentication

  Background:
    * url baseUrl

  Scenario: Unauthenticated notification admin calls fail and internal service key accesses DLQ
    * configure headers = null
    Given path '/api/notifications/dlq/count'
    When method GET
    Then match [401, 403] contains responseStatus

    Given path '/api/notifications/dlq/count'
    And param communityId = 1
    And header X-Internal-Service-Key = internalKey
    When method GET
    Then status 200
