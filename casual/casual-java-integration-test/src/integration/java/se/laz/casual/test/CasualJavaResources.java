/*
 * Copyright (c) 2025 - 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodBuilder;
import io.fabric8.kubernetes.api.model.Service;
import io.fabric8.kubernetes.api.model.ServiceBuilder;

import java.util.Map;

public class CasualJavaResources
{

    public static final String CASUAL_JAVA_CONTAINER_NAME = "casual-java";

    public static final String CASUAL_JAVA_CONTAINER_IMAGE_3_2_46 = "harbor.local:443/library/casual-java:3.2.46";
    public static final String CASUAL_JAVA_CONTAINER_IMAGE_3_2_47 = "harbor.local:443/library/casual-java:3.2.47";
    public static final String CASUAL_JAVA_CONTAINER_IMAGE_3_2_49 = "harbor.local:443/library/casual-java:3.2.49";
    public static final String CASUAL_JAVA_CONTAINER_IMAGE_3_2_49_GSON = "harbor.local:443/library/casual-java:3.2.49-gson";
    public static final String CASUAL_JAVA_CONTAINER_IMAGE_3_4_8 = "harbor.local:443/library/casual-java:3.4.8";
    public static final String CASUAL_JAVA_CONTAINER_IMAGE_3_7_4 = "harbor.local:443/library/casual-java:3.7.4";
    public static final String CASUAL_JAVA_CONTAINER_IMAGE_3_8_0 = "harbor.local:443/library/casual-java:3.8.0";
    public static final String CASUAL_JAVA_CONTAINER_IMAGE_3_8_0_GSON = "harbor.local:443/library/casual-java:3.8.0-gson";

    public static final String CASUAL_JAVA_CONTAINER_IMAGE = CASUAL_JAVA_CONTAINER_IMAGE_3_8_0;
    public static final String SIMPLE_CASUAL_JAVA_POD_NAME = "casual-java";
    public static final String SIMPLE_CASUAL_JAVA_POD_NAME_2 = "casual-java-2";

    public static final Map<String, String> SELECTOR = Map.of( "app", "casual-java-app" );
    public static final Map<String, String> SELECTOR_2 = Map.of( "app", "casual-java-app-2" );

    public static final String SIMPLE_CASUAL_JAVA_SERVICE_NAME = "casual-java-service";
    public static final String SIMPLE_CASUAL_JAVA_SERVICE_NAME_2 = "casual-java-service-2";

    public static final Pod SIMPLE_CASUAL_JAVA_POD = new PodBuilder()
            .withNewMetadata()
                .withName( SIMPLE_CASUAL_JAVA_POD_NAME )
                .addToLabels( SELECTOR )
            .endMetadata()
            .withNewSpec()
                .addNewContainer()
                    .withName( CASUAL_JAVA_CONTAINER_NAME )
                    .withImage( CASUAL_JAVA_CONTAINER_IMAGE )
                    .withImagePullPolicy( "Always" )
                    .addNewPort().withContainerPort( 7771 ).endPort()
                    .addNewPort().withContainerPort( 7772 ).endPort()
                    .addNewPort().withContainerPort( 8080 ).endPort()
                    .addNewPort().withContainerPort( 9990 ).endPort()
                    .withNewReadinessProbe()
                        .withNewTcpSocket()
                            .withNewPort()
                                .withValue( 7772 )
                            .endPort()
                        .endTcpSocket()
                    .endReadinessProbe()
                    .addNewEnv().withName( "CASUAL_HOST" ).withValue( CasualResources.SIMPLE_CASUAL_SERVICE_NAME ).endEnv()
                    .addNewEnv().withName( "CASUAL_PORT" ).withValue( "7771" ).endEnv()
                    .addNewEnv().withName( "CASUAL_CALLER_CONNECTION_FACTORY_JNDI_SEARCH_ROOT" ).withValue( "java:/eis" ).endEnv()
                    .addNewEnv().withName( "CASUAL_FIELD_TABLE" ).withValue( "/opt/jboss/wildfly/casual/configs/casual-fields.json" ).endEnv()
                    .addNewEnv().withName( "CASUAL_NETWORK_OUTBOUND_ENABLE_LOGHANDLER" ).withValue( "false" ).endEnv()
                    .addNewEnv().withName( "CASUAL_NETWORK_INBOUND_ENABLE_LOGHANDLER" ).withValue( "false" ).endEnv()
                    //.addNewEnv().withName( "JAVA_OPTS" ).withValue( "-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=9991" ).endEnv()
                .endContainer()
            .endSpec()
        .build();

    public static final Pod SIMPLE_CASUAL_JAVA_POD_2 = new PodBuilder()
            .withNewMetadata()
            .withName( SIMPLE_CASUAL_JAVA_POD_NAME_2 )
            .addToLabels( SELECTOR_2 )
            .endMetadata()
            .withNewSpec()
            .addNewContainer()
            .withName( CASUAL_JAVA_CONTAINER_NAME )
            .withImage( CASUAL_JAVA_CONTAINER_IMAGE )
            .withImagePullPolicy( "Always" )
            .addNewPort().withContainerPort( 7771 ).endPort()
            .addNewPort().withContainerPort( 7772 ).endPort()
            .addNewPort().withContainerPort( 8080 ).endPort()
            .addNewPort().withContainerPort( 9990 ).endPort()
            .withNewReadinessProbe()
            .withNewTcpSocket()
            .withNewPort()
            .withValue( 7772 )
            .endPort()
            .endTcpSocket()
            .endReadinessProbe()
            .addNewEnv().withName( "CASUAL_HOST" ).withValue( SIMPLE_CASUAL_JAVA_SERVICE_NAME ).endEnv()
            .addNewEnv().withName( "CASUAL_PORT" ).withValue( "7772" ).endEnv()
            .addNewEnv().withName( "CASUAL_CALLER_CONNECTION_FACTORY_JNDI_SEARCH_ROOT" ).withValue( "java:/eis" ).endEnv()
            .addNewEnv().withName( "CASUAL_FIELD_TABLE" ).withValue( "/opt/jboss/wildfly/casual/configs/casual-fields.json" ).endEnv()
            .addNewEnv().withName( "CASUAL_NETWORK_OUTBOUND_ENABLE_LOGHANDLER" ).withValue( "false" ).endEnv()
            .addNewEnv().withName( "CASUAL_NETWORK_INBOUND_ENABLE_LOGHANDLER" ).withValue( "false" ).endEnv()
            .endContainer()
            .endSpec()
            .build();

    public static final Service SIMPLE_CASUAL_JAVA_SERVICE = new ServiceBuilder()
            .withNewMetadata()
                .withName( SIMPLE_CASUAL_JAVA_SERVICE_NAME )
            .endMetadata()
            .withNewSpec()
                .addToSelector( SELECTOR )
                .addNewPort().withName( "output" ).withPort( 7771 ).endPort()
                .addNewPort().withName( "inbound" ).withPort( 7772 ).endPort()
                .addNewPort().withName( "http" ).withPort( 8080 ).endPort()
                .addNewPort().withName( "admin" ).withPort( 9990 ).endPort()
            .endSpec()
            .build();

    public static final Service SIMPLE_CASUAL_JAVA_SERVICE_2 = new ServiceBuilder()
            .withNewMetadata()
            .withName( SIMPLE_CASUAL_JAVA_SERVICE_NAME_2 )
            .endMetadata()
            .withNewSpec()
            .addToSelector( SELECTOR_2 )
            .addNewPort().withName( "output" ).withPort( 7771 ).endPort()
            .addNewPort().withName( "inbound" ).withPort( 7772 ).endPort()
            .addNewPort().withName( "http" ).withPort( 8080 ).endPort()
            .addNewPort().withName( "admin" ).withPort( 9990 ).endPort()
            .endSpec()
            .build();


}
