CREATE UNIQUE INDEX uq_ranking_configuration_name_version_ci
    ON ranking_configuration (LOWER(name), version);
