package edu.cs5800.radlearn;

import java.util.List;

class Catalogue {
    private static final String SOURCE = "https://commons.wikimedia.org/wiki/File:Chest_Xray_";
    private static CaseQuestion.Builder frontal(String id, String topic) {
        return new CaseQuestion.Builder(id, topic).image("/images/view-01.jpg", SOURCE + "PA_3-8-2010.png");
    }
    private static CaseQuestion.Builder lateral(String id, String topic) {
        return new CaseQuestion.Builder(id, topic).image("/images/view-02.jpg", SOURCE + "Lateral_3-8-2010.png");
    }

    static final List<CaseQuestion> ALL = List.of(
        frontal("R01", "Projection").ask("Which description matches this view?",
            "Frontal chest view", "Lateral chest view", "Axial cross-section")
            .answer(0, "Both lungs appear side by side. The source identifies this as a posteroanterior (PA) radiograph.").build(),
        lateral("R02", "Projection").ask("Which view shows the chest in profile?",
            "Frontal view", "Lateral view", "Coronal CT slice")
            .answer(1, "The spine is seen in profile behind the heart. The two lungs are superimposed in this lateral view.").build(),
        frontal("R03", "Anatomy").ask("Which structures form the curved lower borders of the lung fields?",
            "Clavicles", "Scapulae", "Hemidiaphragms")
            .answer(2, "The right and left domes of the diaphragm form the curved lower borders of the lung fields.").build(),
        lateral("R04", "Anatomy").ask("Which structure forms the segmented column at the back of this view?",
            "Sternum", "Thoracic spine", "Trachea")
            .answer(1, "The stacked vertebral bodies form the thoracic spine along the posterior chest.").build()
    );

    static CaseQuestion get(String id) {
        return ALL.stream().filter(q -> q.id().equals(id)).findFirst().orElseThrow();
    }
}
