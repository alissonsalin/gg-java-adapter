#!/bin/bash
# ============================================================================
# GoldenGate Configuration Setup Guide
# 
# This script documents the GoldenGate configuration for the 
# Java Transformation Adapter with JDBC Replicat
# ============================================================================

# CONFIGURATION FILES CREATED:
# 
# 1. docker/goldengate/dirprm/extract.prm
#    - Extracts CDC events from source MySQL database
#    - Registers Java formatter for transformations
#    - Routes transformed records to trail files
#
# 2. docker/goldengate/dirprm/replicat.prm
#    - Applies transformed records to target MySQL database
#    - Maps source schema to target schema
#    - Uses native JDBC replicat for apply
#
# 3. docker/goldengate/u02/adapter/javaue.properties
#    - Registers TransformationFormatterAdapter
#    - Configures Java formatter options
#
# 4. docker/goldengate/u02/adapter/gg-adapter.properties
#    - Transformation settings (table/column/string truncation)
#    - Logging configuration
#    - Character encoding settings

# ============================================================================
# DATA FLOW
# ============================================================================
# 
# Source MySQL (mysql10)
#        ↓
#   Extract Process (extract.prm)
#        ↓
#   TransformationFormatterAdapter
#        ↓
#   GGAdapterHandler (transformation logic)
#        ↓
#   DefaultTransformer (apply truncation rules)
#        ↓
#   TransformedRecord (JSON in trail)
#        ↓
#   Trail Files (/u02/adapter/output/extract.trail)
#        ↓
#   Replicat Process (replicat.prm)
#        ↓
#   Target MySQL (different schema)

# ============================================================================
# REQUIREMENTS
# ============================================================================
# 
# 1. GoldenGate Extract and Replicat services running
# 2. Java formatter classpath includes gg-adapter-1.0.0-all.jar
# 3. Source and target MySQL databases accessible
# 4. Proper USERID/PASSWORD credentials configured
# 5. Trail file output directory exists (/u02/adapter/output/)

# ============================================================================
# DEPLOYMENT STEPS
# ============================================================================
#
# 1. Build the Java adapter
#    cd f:\workspace\gg-java-adapter
#    gradle shadowJar
#
# 2. Copy JAR to GoldenGate container
#    docker cp build/libs/gg-adapter-1.0.0-all.jar gg-goldengate:/u02/adapter/
#
# 3. Verify configuration files are in place:
#    - docker/goldengate/dirprm/extract.prm
#    - docker/goldengate/dirprm/replicat.prm
#    - docker/goldengate/u02/adapter/javaue.properties
#    - docker/goldengate/u02/adapter/gg-adapter.properties
#
# 4. Create Extract and Replicat in GoldenGate (via adminclient):
#    GGSCI> ADD EXTRACT ext1, INTEGRATED TRANLOG
#    GGSCI> ADD EXTTRAIL /u02/adapter/output/extract.trail, EXTRACT ext1
#    GGSCI> ADD REPLICAT rep1, INTEGRATED TRANLOG, CHECKPOINTTABLE gg_checkpoint
#
# 5. Start Extract and Replicat:
#    GGSCI> START EXTRACT ext1
#    GGSCI> START REPLICAT rep1
#
# 6. Monitor progress:
#    GGSCI> INFO ALL
#    GGSCI> STATS EXTRACT ext1, DETAIL

# ============================================================================
# MONITORING & TROUBLESHOOTING
# ============================================================================
#
# Check Extract status:
#   docker exec gg-goldengate sh -c "tail -f /u02/adapter/output/ggasci.log"
#
# Check Replicat status:
#   docker exec gg-goldengate sh -c "tail -f /u02/adapter/output/replicat.log"
#
# View trail files:
#   docker exec gg-goldengate sh -c "tail /u02/adapter/output/extract.trail"
#
# Verify transformed records in trail (JSON format):
#   docker exec gg-goldengate sh -c "strings /u02/adapter/output/extract.trail | grep -i 'operationType' | head -10"

# ============================================================================
# TRANSFORMATION RULES (DefaultTransformer)
# ============================================================================
#
# Table Name Transformation:
#   - Add "gh_" prefix
#   - Truncate to 34 characters max
#   Example: "employees" -> "gh_employees"
#            "very_long_table_name_here" -> "gh_very_long_table_name_he"
#
# Column Name Transformation:
#   - Truncate to 30 characters max
#   Example: "employee_id" -> "employee_id" (unchanged)
#            "very_long_column_name_field" -> "very_long_column_name_fie"
#
# String Value Transformation:
#   - Truncate to 4000 characters max
#   - Preserve null vs empty string distinction
#
# Configuration can be modified in:
#   docker/goldengate/u02/adapter/gg-adapter.properties

# ============================================================================
# STOPPING & CLEANUP
# ============================================================================
#
# Stop Extract:
#   GGSCI> STOP EXTRACT ext1
#
# Stop Replicat:
#   GGSCI> STOP REPLICAT rep1
#
# Delete Extract (if needed):
#   GGSCI> DELETE EXTRACT ext1
#
# Delete Replicat (if needed):
#   GGSCI> DELETE REPLICAT rep1
#
# Clean trail files:
#   docker exec gg-goldengate sh -c "rm -f /u02/adapter/output/extract.trail*"

echo "Configuration files created successfully!"
echo "Review this file for deployment steps and troubleshooting guidance."
