package bo.ucb.rrhh.reclutamiento.candidate.application;

public enum CatalogKind {
    PUBLICATION_TYPE("publication-types", "el tipo de publicación"),
    AUDIT_TYPE("audit-types", "el tipo de auditoría o consultoría"),
    DISTINCTION_CLASS("distinction-classes", "la clase de distinción"),
    DISTINCTION_TYPE("distinction-types", "el tipo de distinción");

    private final String path;
    private final String displayName;

    CatalogKind(String path, String displayName) {
        this.path = path;
        this.displayName = displayName;
    }

    public String path() {
        return path;
    }

    public String displayName() {
        return displayName;
    }

    public static CatalogKind fromPath(String path) {
        for (CatalogKind kind : values()) {
            if (kind.path.equals(path)) {
                return kind;
            }
        }
        throw new UnknownCatalogException(path);
    }
}
