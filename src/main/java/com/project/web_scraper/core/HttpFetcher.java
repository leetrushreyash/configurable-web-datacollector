package com.project.web_scraper.core;

import com.project.web_scraper.model.FetchResult;

public interface HttpFetcher {
    FetchResult fetch(String url, int timeoutSecond) throws Exception;
}
