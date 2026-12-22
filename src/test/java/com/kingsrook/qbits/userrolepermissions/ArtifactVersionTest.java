/*
 * Copyright (c) 2026 Kingsrook, LLC
 * SPDX-License-Identifier: Apache-2.0
 */

package com.kingsrook.qbits.userrolepermissions;


import com.kingsrook.qqq.backend.core.context.QContext;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;


/*******************************************************************************
 ** Check the version visible to applications using the QBit.
 *******************************************************************************/
class ArtifactVersionTest extends BaseTest
{
   /*******************************************************************************
    ** The Maven build supplies the expected version independently of the resource.
    *******************************************************************************/
   @Test
   void reportsTheBuiltVersion()
   {
      var instance = QContext.getQInstance();
      assertEquals(System.getProperty("qbit.artifactVersion"),
         instance.getQBits().values().stream().filter(bit -> "user-role-permissions".equals(bit.getArtifactId())).findFirst().orElseThrow().getVersion());
   }
}
