package com.airtribe.filesystemassistant.domain_records;

import io.micronaut.serde.annotation.Serdeable;

@Serdeable
public enum OperationStatus {
    SUCCESS,
    ERROR
}