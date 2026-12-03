/*
 * Copyright (c) 2024 - 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.jca

import io.fabric8.kubernetes.api.model.ConfigMap
import io.fabric8.kubernetes.api.model.Pod
import jakarta.json.Json
import jakarta.json.JsonObject
import se.laz.casual.test.CasualJavaResources
import se.laz.casual.test.CasualResources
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
 * Test suite to run against different versions of casual.
 */
abstract class AbstractCasualIntegrationTest extends Specification
{

    @Shared
    TestKube tk

    /**
     * Use to run these test multiple times with different version of casual.
     * @return casual container image to use.
     */
    abstract String getCasualImage();

    def setupSpec()
    {

        Pod casualPod = ImageUpdater.setImage( CasualResources.SIMPLE_CASUAL_POD, getCasualImage(  )  )

        Pod casualJavaPod = CasualJavaResources.SIMPLE_CASUAL_JAVA_POD

        ConfigMap config = ConfigMapFactory.fromFile( "casual-java-config", Paths.get( "src/integration/resources/casual-config-inbound-discover.json") )
        String configFile = "/opt/jboss/wildfly/casual-config.json"
        FileMount fileMount = FileMount.newBuilder(  ).configMap( config ).mountPath( configFile ).build(  )
        casualJavaPod = VolumeMounter.mount( casualJavaPod, fileMount )

        casualJavaPod = casualJavaPod.edit(  ).editSpec(  ).editContainer( 0 )
                .addNewEnv(  )
                .withName( "CASUAL_CONFIG_FILE" )
                .withValue( configFile )
                .endEnv(  )
                .endContainer(  )
                .endSpec(  )
                .build(  )

        tk = TestKube.newBuilder(  )
                .addConfigMap( "casual-java-config", config )
                .addPod( CasualResources.SIMPLE_CASUAL_POD_NAME, casualPod )
                .addPod( CasualJavaResources.SIMPLE_CASUAL_JAVA_POD_NAME, casualJavaPod )
                .addService( "casual-svc", CasualResources.SIMPLE_CASUAL_SERVICE )
                .addService( "casual-java-svc", CasualJavaResources.SIMPLE_CASUAL_JAVA_SERVICE )
                .addProvisioningProbe( "casual connection.", (t)->{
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
                        println( "Casual Connection Failed: " + result )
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

    def "Call echo service for outbound call to casual."()
    {
        given:
        String payload = "This is the message to echo."
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
           response = Http.post( con, "/casual/casual%2Fexample%2Fecho", "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 200
        response.body(  ) == payload
    }

    def "Call domain name service for outbound call to casual."()
    {
        given:
        String payload = ""
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/casual/casual%2Fexample%2Fdomain%2Fname", "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 200
        response.body(  ) == "test-domain\0"
    }

    def "Call multiple services."()
    {
        given:
        String payload = "hi there"
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/casual/"+serviceName, "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == httpCode

        where:
        serviceName                         | httpCode
        "casual%2Fexample%2Fdomain%2Fname"  | 200
        "casual%2Fexample%2Flowercase"      | 200
        "casual%2Fexample%2Ferror%2Fsystem" | 500
        "casual%2Fexample%2Fdomain%2Fname"  | 200
        "casual%2Fexample%2Flowercase"      | 200
    }

    def "Call lowercase service for outbound call to casual."()
    {
        given:
        String payload = "THIS IS UPPERCASE"
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/casual/casual%2Fexample%2Flowercase", "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 200
        response.body(  ) == payload.toLowerCase()
    }

    def "Call uppercase service for outbound call to casual."()
    {
        given:
        String payload = "this is lowercase"
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/casual/casual%2Fexample%2Fuppercase", "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 200
        response.body(  ) == payload.toUpperCase()
    }

    def "Call error/system service for outbound call to casual."()
    {
        given:
        String payload = ""
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/casual/casual%2Fexample%2Ferror%2Fsystem", "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 500
        response.body(  ).contains( "TPESVCERR" )
    }

    def "Call non-existing service for outbound call to casual."()
    {
        given:
        String payload = ""
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/casual/casual%2Fnon-existing", "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 500
        response.body(  ).contains( "TPENOENT" )
    }

    def "Check service list casual."()
    {
        when:
        String[] command = ["sh", "-c", "source \$CASUAL_DOMAIN_HOME/casual.env && casual service --list-services" ]
        ExecResult result = tk.getController(  ).executeCommand( "casual", command )

        then:
        result.getExitCode(  ) == 0
        result.getOutput(  ).contains( "casual/example/echo" )
    }

    def "enqueue then dequeue."()
    {
        given:
        String payload = "queue message body."
        String queueName = "ex1"
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/queue/enqueue/"+queueName, "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 200
        response.body(  ) != ""

        when:
        String messageId = response.body(  )
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/queue/dequeue/"+queueName+"?uuid="+messageId, "application/casual-x-octet", "" )
        }

        then:
        response != null
        response.statusCode(  ) == 200
        JsonObject jo = Json.createReader( new StringReader( response.body(  ) ) ).readObject(  )
        jo.getString( "id" ) == messageId
        jo.getString( "payload" ) == payload
    }

    def "enqueue invalid queue name."()
    {
        given:
        String payload = "queue message body."
        String queueName = "invalidQueueName"
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/queue/enqueue/"+queueName, "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 500
        response.body(  ).contains( "TPENOENT" )
    }

    def "dequeue invalid queue name."()
    {
        given:
        String payload = ""
        String queueName = "invalidQueueName"
        HttpResponse<String> response

        when:
        try( KubeConnection con = tk.getConnection( "casual-java-svc", 8080 ) )
        {
            response = Http.post( con, "/queue/dequeue/"+queueName, "application/casual-x-octet", payload )
        }

        then:
        response != null
        response.statusCode(  ) == 500
        response.body(  ).contains( "TPENOENT" )
    }

    def "Call inbound echo casual to casual java."()
    {
        given:
        String payload = "This is what i want to echo back."
        String serviceName = "casual/example/java/echo"
        String pod = CasualResources.SIMPLE_CASUAL_POD_NAME

        String actualCommand = "source \$CASUAL_DOMAIN_HOME/casual.env && echo -n '${payload}' | casual buffer --compose | casual call --service ${serviceName} | casual buffer --extract"
        String[] command = ["sh", "-c", actualCommand ]
        when:
        ExecResult result = tk.getController(  ).executeCommand( pod, command )

        then:
        result.getExitCode(  ) == 0
        result.getOutput(  ) == payload
    }

    def "Call echo service inbound for java via outbound call to casual."()
    {
        given:
        String payload = "This is the message to echo."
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

    def "Call some misbehaving services in java, nothing should hang, should get expected errors."(String casualJavaMisbehavingService, String expectedCasualErrorCode) {
        when:
        String[] command = ["sh", "-c", "source \$CASUAL_DOMAIN_HOME/casual.env && echo '{}' | casual buffer --compose | casual call --service ${casualJavaMisbehavingService} | casual buffer --extract"]
        ExecResult result = tk.getController().executeCommand("casual", command)

        then:
        result.exitCode == 0
        result.getOutput().contains(expectedCasualErrorCode)

        where:
        casualJavaMisbehavingService                      | expectedCasualErrorCode
        "casual/example/java/misbehaving/can-handle"      | "TPENOENT"
        "casual/example/java/misbehaving/is-available"    | "TPESYSTEM"
        "casual/example/java/misbehaving/discovery"       | "TPENOENT"
        "casual/example/java/misbehaving/crashing-buffer" | "TPESYSTEM"
        "casual/example/java/misbehaving/any"             | "TPESYSTEM"
    }
}
