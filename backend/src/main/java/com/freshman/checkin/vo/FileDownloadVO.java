package com.freshman.checkin.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.File;

@Data
@AllArgsConstructor
public class FileDownloadVO {

    private File file;
    private String originalName;
    private String mimeType;
}
