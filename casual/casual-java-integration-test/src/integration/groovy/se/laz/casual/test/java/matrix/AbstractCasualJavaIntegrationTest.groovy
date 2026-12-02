/*
 * Copyright (c) 2024 - 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.java.matrix

import io.fabric8.kubernetes.api.model.ConfigMap
import io.fabric8.kubernetes.api.model.Pod
import se.laz.casual.test.CasualJavaResources
import se.laz.casual.test.Http
import se.laz.casual.test.tdk8s.TestKube
import se.laz.casual.test.tdk8s.connection.KubeConnection
import se.laz.casual.test.tdk8s.exec.ExecResult
import se.laz.casual.test.tdk8s.resources.ConfigMapFactory
import se.laz.casual.test.tdk8s.resources.FileMount
import se.laz.casual.test.tdk8s.resources.ImageUpdater
import se.laz.casual.test.tdk8s.resources.VolumeMounter
import spock.lang.Shared
import spock.lang.Specification

import java.net.http.HttpResponse
import java.nio.file.Paths
import java.util.concurrent.TimeUnit

/**
 * Test suite to run against different versions of casual-java.
 */
abstract class AbstractCasualJavaIntegrationTest extends Specification
{

    @Shared
    TestKube tk

    /**
     * Use to run these test multiple times with different version of casual.
     * @return casual container image to use.
     */
    abstract String getCasualJavaImage();

    String getNetworkProtocolStrictValidation(){
        return "true";
    }

    def setupSpec()
    {
        Pod casualJavaFrontEnd = CasualJavaResources.SIMPLE_CASUAL_JAVA_POD_2

        Pod casualJavaBackend = ImageUpdater.setImage( CasualJavaResources.SIMPLE_CASUAL_JAVA_POD, getCasualJavaImage(  )  )

        casualJavaBackend = casualJavaBackend.edit().editSpec().editContainer( 0 )
                .editMatchingEnv( env -> env.getName().equals( "CASUAL_HOST") )
                            .withValue(CasualJavaResources.SIMPLE_CASUAL_JAVA_SERVICE_NAME_2).endEnv()
                .editMatchingEnv( env -> env.getName().equals( "CASUAL_PORT") )
                .withValue( "7772" ).endEnv()
                .addNewEnv().withName( "CASUAL_NETWORK_PROTOCOL_STRICT_VALIDATION" ).withValue( getNetworkProtocolStrictValidation() ).endEnv()
                .endContainer().endSpec().build()

        casualJavaFrontEnd = casualJavaFrontEnd.edit().editSpec().editContainer( 0 )
                .addNewEnv().withName( "CASUAL_NETWORK_PROTOCOL_STRICT_VALIDATION" ).withValue( getNetworkProtocolStrictValidation() ).endEnv()
                .endContainer().endSpec().build()

        ConfigMap config = ConfigMapFactory.fromFile( "casual-java-config", Paths.get( "src/integration/resources/casual-config-inbound-discover.json") )
        String configFile = "/opt/jboss/wildfly/casual-config.json"
        FileMount fileMount = FileMount.newBuilder(  ).configMap( config ).mountPath( configFile ).build(  )
        casualJavaBackend = VolumeMounter.mount( casualJavaBackend, fileMount )
        casualJavaFrontEnd = VolumeMounter.mount( casualJavaFrontEnd, fileMount )

        casualJavaBackend = casualJavaBackend.edit(  ).editSpec(  ).editContainer( 0 )
                .addNewEnv(  )
                .withName( "CASUAL_CONFIG_FILE" )
                .withValue( configFile )
                .endEnv(  )
                .endContainer(  )
                .endSpec(  )
                .build(  )

        tk = TestKube.newBuilder(  )
                .addConfigMap( "casual-java-config", config )
                .addPod( CasualJavaResources.SIMPLE_CASUAL_JAVA_POD_NAME,  casualJavaBackend )
                .addPod( CasualJavaResources.SIMPLE_CASUAL_JAVA_POD_NAME_2, casualJavaFrontEnd )
                .addService( "casual-java-svc", CasualJavaResources.SIMPLE_CASUAL_JAVA_SERVICE )
                .addService( "casual-java-svc-2", CasualJavaResources.SIMPLE_CASUAL_JAVA_SERVICE_2 )
                .addProvisioningProbe( "casual inbound connection casual-java-2.", (t)->{
                    String body = "{\"hello\":\"there\"}"
                    String[] command = ["sh", "-c",
                                        "curl -s http://localhost:8080/casual/casual%2Fexample%2Fjava%2Fecho " +
                                                "-H 'Content-Type: application/casual-x-octet' " +
                                                "-d '" + body + "'"]
                    ExecResult result = t.getController(  ).executeCommandAsync( CasualJavaResources.SIMPLE_CASUAL_JAVA_POD_NAME_2, command )
                            .get( 5, TimeUnit.SECONDS )
                    boolean passed = result.getExitCode(  ) == 0 && result.getOutput() == body
                    if( !passed )
                    {
                        println( "Casual Inbound Connection Failed: " + result )
                    }
                    return passed
                } )
                .addProvisioningProbe( "casual inbound connection casual-java.", (t)->{
                    String body = "{\"hello\":\"there\"}"
                    String[] command = ["sh", "-c",
                                        "curl -s http://localhost:8080/casual/casual%2Fexample%2Fjava%2Fecho " +
                                                "-H 'Content-Type: application/casual-x-octet' " +
                                                "-d '" + body + "'"]
                    ExecResult result = t.getController(  ).executeCommandAsync( CasualJavaResources.SIMPLE_CASUAL_JAVA_POD_NAME, command )
                            .get( 5, TimeUnit.SECONDS )
                    boolean passed = result.getExitCode(  ) == 0 && result.getOutput() == body
                    if( !passed )
                    {
                        println( "Casual Inbound Connection Failed: " + result )
                    }
                    return passed
                } )
                .build(  )

        long start = System.currentTimeMillis(  )
        tk.init(  )
        long end = System.currentTimeMillis(  )
        println( "Init duration: " + (end - start ) )
    }

    def cleanupSpec()
    {
        long start = System.currentTimeMillis(  )
        tk.destroy(  )
        long end = System.currentTimeMillis(  )
        println( "Destroy duration: " + ( end - start ) )

    }

    def "Call service front to back."()
    {
        given:
        String payload = "{\"id\":1,\"name\":\"myname\"}"
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc-2", 8080 ) )
        {
           response = Http.post( con, "/casual/casual%2Fexample%2Fjava%2Fecho", "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 200
        response.body(  ) == payload
    }

    def "Call service back to front."()
    {
        given:
        String payload = "{\"id\":1,\"name\":\"myname\"}"
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/casual/casual%2Fexample%2Fjava%2Fecho", "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 200
        response.body(  ) == payload
    }
}
