package au.org.ala.spatial.portal

import grails.converters.JSON

class SpeciesListCacheService {
    def grailsApplication
    def hubWebService
    def grailsCacheManager

    def getAreaReportSpeciesLists() {
        def lists = []
        if (grailsApplication.config.lists.invasiveSpeciesUrl) {
            def query = getInvasiveQValue()
            if (query) {
                lists << [name: 'Invasive Species', query: query, defaultSelected: true]
            }
        }
        if (grailsApplication.config.lists.threatenedSpeciesUrl) {
            def query = getThreatenedQValue()
            if (query) {
                lists << [name: 'Threatened Species', query: query, defaultSelected: true]
            }
        }

        (grailsApplication.config.lists.areaReportSpeciesLists ?: []).each { list ->
            def query = list.query
            if (!query && list.url) {
                query = getSpeciesListQuery(list.url)
            }

            if (list.name && query) {
                lists << [name: list.name, query: query, defaultSelected: list.defaultSelected == true]
            }
        }
        return lists
    }

    private String getSpeciesListQuery(String path) {
        getSpeciesListQuery(path, 'areaReportSpeciesListsCache', path)
    }

    private String getSpeciesListQuery(String path, String cacheName, String cacheKey) {
        def cache = grailsCacheManager.getCache(cacheName)
        def cachedQuery = cache.get(cacheKey)?.get()
        if (cachedQuery != null) {
            return cachedQuery
        }

        log.info("Refreshing ${cacheName}")
        try {
            def url = path.startsWith('http') ? path : "${grailsApplication.config.lists.url}${path}"
            def response = JSON.parse(hubWebService.getUrl(url, null, false)) as Map
            def listIds = response.lists.collect { it.dataResourceUid ?: it.id }.findAll { it }
            def query = listIds ? "species_list_uid:(${listIds.join(' OR ')})" : ''
            if (query) {
                cache.put(cacheKey, query)
            }
            return query
        } catch (err) {
            log.error("Failed to fetch species list query from ${path} for ${cacheName}. Next cache refresh attempt will occur in 15 minutes. ", err)
            return ''
        }
    }

    def getThreatenedQValue() {
        if (grailsApplication.config.lists.url == '') {
            log.warn("No species lists URL configured in application. Threatened species lists query for threatenedQCache is therefore set to empty value.")
            return ''
        }
        getSpeciesListQuery(grailsApplication.config.lists.threatenedSpeciesUrl, 'threatenedQCache', 'threatenedQ')
    }

    def getInvasiveQValue() {
        if (grailsApplication.config.lists.url == '') {
            log.warn("No species lists URL configured in application. Invasive species lists query for invasiveQCache is therefore set to empty value.")
            return ''
        }
        getSpeciesListQuery(grailsApplication.config.lists.invasiveSpeciesUrl, 'invasiveQCache', 'invasiveQ')
    }
}
