package com.project.web_scraper.core;

import com.project.web_scraper.model.ParsedDocument;

public interface HtmlParser {
    ParsedDocument parse(String html) throws Exception;
}
