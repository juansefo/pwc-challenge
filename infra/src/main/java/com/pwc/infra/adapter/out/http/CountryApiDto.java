package com.pwc.infra.adapter.out.http;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CountryApiDto(String cca3, List<String> borders) {}
