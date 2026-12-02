package au.org.ala.spatial.portal

import grails.testing.services.ServiceUnitTest
import spock.lang.Specification

class SpeciesListCacheServiceSpec extends Specification implements ServiceUnitTest<SpeciesListCacheService> {

    HubWebService hubWebService = Mock(HubWebService)

    @Override
    Closure doWithConfig() {
        { config ->
            config.lists.url = 'https://lists.example.org'
            config.lists.areaReportSpeciesLists = []
            config.lists.threatenedSpeciesUrl = ''
            config.lists.invasiveSpeciesUrl = ''
        }
    }

    def setup() {
        service.hubWebService = hubWebService
    }

    void "returns configured area report queries and selection defaults"() {
        given:
        config.lists.areaReportSpeciesLists = [
                [name: 'Local priorities', query: 'species_list_uid:dr123', defaultSelected: true],
                [name: 'Other list', query: 'species_list_uid:dr456', defaultSelected: false]
        ]

        when:
        def lists = service.getAreaReportSpeciesLists()

        then:
        0 * hubWebService._
        lists == [
                [name: 'Local priorities', query: 'species_list_uid:dr123', defaultSelected: true],
                [name: 'Other list', query: 'species_list_uid:dr456', defaultSelected: false]
        ]
    }

    void "resolves configured list URLs to cached biocache queries"() {
        given:
        config.lists.areaReportSpeciesLists = [
                [name: 'Regional priorities', url: '/ws/speciesList/?isPriority=eq:true', defaultSelected: false]
        ]
        def cachedQueries = [:]
        def cache = new Expando(
                get: { key -> cachedQueries.containsKey(key) ? new Expando(get: { cachedQueries[key] }) : null },
                put: { key, value -> cachedQueries[key] = value }
        )
        service.grailsCacheManager = new Expando(getCache: { name -> cache })

        when:
        def lists = service.getAreaReportSpeciesLists()
        def cachedLists = service.getAreaReportSpeciesLists()

        then:
        1 * hubWebService.getUrl('https://lists.example.org/ws/speciesList/?isPriority=eq:true', null, false) >>
                '{"lists":[{"dataResourceUid":"dr123"},{"id":"dr456"}]}'
        lists == [[name: 'Regional priorities', query: 'species_list_uid:(dr123 OR dr456)', defaultSelected: false]]
        cachedLists == lists
    }
}
