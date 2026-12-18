/*
 * Copyright (c) 2021-2025 Kingsrook, LLC
 * SPDX-License-Identifier: Apache-2.0
 */

/*
 * QQQ - Low-code Application Framework for Engineers.
 * Copyright (C) 2021-2025.  Kingsrook, LLC
 * 651 N Broad St Ste 205 # 6917 | Middletown DE 19709 | United States
 * contact@kingsrook.com
 * https://github.com/Kingsrook/
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.kingsrook.qbits.userrolepermissions;


import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import com.kingsrook.qbits.userrolepermissions.model.User;
import com.kingsrook.qqq.backend.core.exceptions.QException;
import com.kingsrook.qqq.backend.core.model.metadata.MetaDataProducerHelper;
import com.kingsrook.qqq.backend.core.model.metadata.MetaDataProducerInterface;
import com.kingsrook.qqq.backend.core.model.metadata.QInstance;
import com.kingsrook.qqq.backend.core.model.metadata.producers.PossibleValueSourceOfTableGenericMetaDataProducer;
import com.kingsrook.qqq.backend.core.model.metadata.producers.RecordEntityToTableGenericMetaDataProducer;
import com.kingsrook.qqq.backend.core.model.metadata.qbits.QBitMetaData;
import com.kingsrook.qqq.backend.core.model.metadata.qbits.QBitProducer;


/*******************************************************************************
 **
 *******************************************************************************/
public class UserRolePermissionsQBitProducer implements QBitProducer
{
   private static final String VERSION = ResourceBundle.getBundle("com.kingsrook.qbits.userrolepermissions.artifact", Locale.ROOT).getString("version");

   private UserRolePermissionsQBitConfig userRolePermissionsQBitConfig;



   /***************************************************************************
    **
    ***************************************************************************/
   @Override
   public void produce(QInstance qInstance, String namespace) throws QException
   {
      QBitMetaData qBitMetaData = new QBitMetaData()
         .withGroupId("com.kingsrook.qbits")
         .withArtifactId("user-role-permissions")
         .withVersion(VERSION)
         .withNamespace(namespace)
         .withConfig(userRolePermissionsQBitConfig);
      qInstance.addQBit(qBitMetaData);

      List<MetaDataProducerInterface<?>> producers = MetaDataProducerHelper.findProducers(getClass().getPackageName());

      ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
      // if the user-table is not to be provided by this qbit, then remove any meta-data producers that came from that entity class //
      ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
      if(userRolePermissionsQBitConfig.getUserTableConfig() != null && !userRolePermissionsQBitConfig.getUserTableConfig().getDoProvideTable())
      {
         Iterator<MetaDataProducerInterface<?>> iterator = producers.iterator();
         while(iterator.hasNext())
         {
            MetaDataProducerInterface<?> producer = iterator.next();
            if(producer.getSourceClass().equals(User.class))
            {
               if(producer.getClass().equals(RecordEntityToTableGenericMetaDataProducer.class)
                  || producer.getClass().equals(PossibleValueSourceOfTableGenericMetaDataProducer.class))
               {
                  iterator.remove();
               }
            }
         }
      }

      finishProducing(qInstance, qBitMetaData, userRolePermissionsQBitConfig, producers);
   }



   /*******************************************************************************
    ** Getter for userRolePermissionsQBitConfig
    *******************************************************************************/
   public UserRolePermissionsQBitConfig getUserRolePermissionsQBitConfig()
   {
      return (this.userRolePermissionsQBitConfig);
   }



   /*******************************************************************************
    ** Setter for userRolePermissionsQBitConfig
    *******************************************************************************/
   public void setUserRolePermissionsQBitConfig(UserRolePermissionsQBitConfig userRolePermissionsQBitConfig)
   {
      this.userRolePermissionsQBitConfig = userRolePermissionsQBitConfig;
   }



   /*******************************************************************************
    ** Fluent setter for userRolePermissionsQBitConfig
    *******************************************************************************/
   public UserRolePermissionsQBitProducer withUserRolePermissionsQBitConfig(UserRolePermissionsQBitConfig userRolePermissionsQBitConfig)
   {
      this.userRolePermissionsQBitConfig = userRolePermissionsQBitConfig;
      return (this);
   }

}
