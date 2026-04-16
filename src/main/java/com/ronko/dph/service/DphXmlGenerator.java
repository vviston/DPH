package com.ronko.dph.service;

import com.ronko.dph.model.DphSubmission;
import com.ronko.dph.model.UserSettings;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Map;

public class DphXmlGenerator {

    private final UserSettings settings;
    private final DphSubmission submission;
    private final XmlTemplateManager templateManager;
    private final XmlTemplateEngine templateEngine;

    public DphXmlGenerator(UserSettings settings, DphSubmission submission) {
        this.settings = settings;
        this.submission = submission;
        this.templateManager = XmlTemplateManager.getInstance();
        this.templateEngine = new XmlTemplateEngine();
    }

    public String generateDPHDP3AsString() throws Exception {
        return generateFromTemplate("dphdp3");
    }

    public String generateDPHKH1AsString() throws Exception {
        return generateFromTemplate("dphkh1");
    }

    private String generateFromTemplate(String templateType) throws IOException {
        String template = "dphdp3".equals(templateType)
                ? templateManager.loadDphdp3Template()
                : templateManager.loadDphkh1Template();
        Map<String, String> context = templateEngine.buildContext(settings, submission);
        return templateEngine.process(template, context);
    }

    public String generateDPHDP3(File directory) throws Exception {
        String filename = generateFilename("dphdp3");
        File outputFile = new File(directory, filename);
        String content = generateFromTemplate("dphdp3");
        Files.writeString(outputFile.toPath(), content);
        return filename;
    }

    public String generateDPHKH1(File directory) throws Exception {
        String filename = generateFilename("dphkh1");
        File outputFile = new File(directory, filename);
        String content = generateFromTemplate("dphkh1");
        Files.writeString(outputFile.toPath(), content);
        return filename;
    }

    private String generateFilename(String type) {
        return String.format("%s-%s-%d-%dm.xml",
                settings.getPrijmeni().toLowerCase(),
                type,
                submission.getYear(),
                submission.getMonth());
    }
}
