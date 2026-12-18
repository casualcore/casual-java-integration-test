/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */

package se.laz.casual.test.java.matrix

import se.laz.casual.test.CasualJavaResources

class Casual_3_2_46_IntegrationTest extends AbstractCasualJavaIntegrationTest
{
    @Override
    String getCasualJavaImage()
    {
        return CasualJavaResources.CASUAL_JAVA_CONTAINER_IMAGE_3_2_46
    }

    @Override
    String getNetworkProtocolStrictValidation() {
        return "false"
    }
}
