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

package com.kingsrook.qbits.userrolepermissions.utils;


import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import com.kingsrook.qbits.userrolepermissions.model.Permission;
import com.kingsrook.qbits.userrolepermissions.model.Role;
import com.kingsrook.qbits.userrolepermissions.model.RolePermissionInt;
import com.kingsrook.qbits.userrolepermissions.model.UserPermissionInt;
import com.kingsrook.qbits.userrolepermissions.model.UserRoleInt;
import com.kingsrook.qqq.backend.core.actions.tables.QueryAction;
import com.kingsrook.qqq.backend.core.context.QContext;
import com.kingsrook.qqq.backend.core.exceptions.QException;
import com.kingsrook.qqq.backend.core.model.actions.tables.query.QCriteriaOperator;
import com.kingsrook.qqq.backend.core.model.actions.tables.query.QFilterCriteria;
import com.kingsrook.qqq.backend.core.model.actions.tables.query.QQueryFilter;
import com.kingsrook.qqq.backend.core.model.actions.tables.query.QueryInput;
import com.kingsrook.qqq.backend.core.model.actions.tables.query.QueryJoin;
import com.kingsrook.qqq.backend.core.model.actions.tables.query.QueryOutput;
import com.kingsrook.qqq.backend.core.model.data.QRecord;
import com.kingsrook.qqq.backend.core.model.metadata.QInstance;
import com.kingsrook.qqq.backend.core.model.metadata.joins.QJoinMetaData;
import com.kingsrook.qqq.backend.core.utils.CollectionUtils;
import com.kingsrook.qqq.backend.core.utils.memoization.Memoization;


/*******************************************************************************
 **
 *******************************************************************************/
public class PermissionManager
{
   private static final PermissionManager INSTANCE = new PermissionManager();
   private static final Duration CACHE_TIMEOUT = Duration.ofSeconds(60);

   private final Map<QInstance, InstanceCache> caches = Collections.synchronizedMap(new WeakHashMap<>());



   /***************************************************************************
    ** Retain only identifiers and grants so an unloaded application can be collected.
    ***************************************************************************/
   private static class InstanceCache
   {
      private final Memoization<Integer, Set<String>> byUser = new Memoization<Integer, Set<String>>().withTimeout(CACHE_TIMEOUT);
      private final Memoization<Set<Integer>, Set<String>> byRoles = new Memoization<Set<Integer>, Set<String>>().withTimeout(CACHE_TIMEOUT);
      private final Memoization<Integer, Set<Integer>> memberships = new Memoization<Integer, Set<Integer>>().withTimeout(CACHE_TIMEOUT);
   }



   /***************************************************************************
    ** Resolve the active application at lookup time, after context initialization.
    ***************************************************************************/
   private InstanceCache cache()
   {
      return (caches.computeIfAbsent(QContext.getQInstance(), ignored -> new InstanceCache()));
   }



   /*******************************************************************************
    ** Singleton constructor
    *******************************************************************************/
   private PermissionManager()
   {

   }



   /*******************************************************************************
    ** Singleton accessor
    *******************************************************************************/
   public static PermissionManager getInstance()
   {
      return (INSTANCE);
   }



   /***************************************************************************
    **
    ***************************************************************************/
   public void flushCacheForUpdatedUserIds(Collection<Integer> userIds)
   {
      InstanceCache cache = cache();
      for(Integer userId : CollectionUtils.nonNullCollection(userIds))
      {
         cache.byUser.clearKey(userId);
         cache.memberships.clearKey(userId);
      }
   }



   /***************************************************************************
    **
    ***************************************************************************/
   public void flushCacheForUpdatedRoleIds(Collection<Integer> roleIds)
   {
      if(CollectionUtils.nullSafeIsEmpty(roleIds))
      {
         return;
      }

      flushEffectivePermissions();
   }



   /***************************************************************************
    ** A permission name can be granted directly or through many role combinations.
    ** Invalidate both views without querying the membership table on each write.
    ***************************************************************************/
   public void flushEffectivePermissions()
   {
      InstanceCache cache = cache();
      cache.byRoles.clear();
      cache.byUser.clear();
   }



   /***************************************************************************
    **
    ***************************************************************************/
   public void flushAllCache()
   {
      caches.clear();
   }



   /***************************************************************************
    **
    ***************************************************************************/
   public Set<String> getEffectivePermissionsForUser(Integer userId) throws QException
   {
      if(userId == null)
      {
         return (Collections.emptySet());
      }

      return (new HashSet<>(cache().byUser.getResultThrowing(userId, this::doGetEffectivePermissionsForUser)
         .orElseThrow(() -> new QException("Could not get effective permissions for user with id: " + userId))));
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private Set<String> doGetEffectivePermissionsForUser(Integer userId) throws QException
   {
      QInstance qInstance = QContext.getQInstance();

      ////////////////////////////////
      // query for role permissions //
      ////////////////////////////////
      QueryOutput roleQueryOutput = new QueryAction().execute(new QueryInput(Permission.TABLE_NAME)
         .withQueryJoin(new QueryJoin(RolePermissionInt.TABLE_NAME)
            .withBaseTableOrAlias(Permission.TABLE_NAME)
            .withJoinMetaData(qInstance.getJoin(QJoinMetaData.makeInferredJoinName(Permission.TABLE_NAME, RolePermissionInt.TABLE_NAME))))

         .withQueryJoin(new QueryJoin(Role.TABLE_NAME)
            .withBaseTableOrAlias(RolePermissionInt.TABLE_NAME)
            .withJoinMetaData(qInstance.getJoin(QJoinMetaData.makeInferredJoinName(Role.TABLE_NAME, RolePermissionInt.TABLE_NAME))))

         .withQueryJoin(new QueryJoin(UserRoleInt.TABLE_NAME)
            .withBaseTableOrAlias(Role.TABLE_NAME)
            .withJoinMetaData(qInstance.getJoin(QJoinMetaData.makeInferredJoinName(Role.TABLE_NAME, UserRoleInt.TABLE_NAME))))

         .withFilter(new QQueryFilter().withCriteria(UserRoleInt.TABLE_NAME + ".userId", QCriteriaOperator.EQUALS, userId)));

      List<QRecord> rolePermissions     = roleQueryOutput.getRecords();
      Set<String>   permissionsFromRole = rolePermissions.stream().map(r -> r.getValueString("name")).collect(Collectors.toSet());

      ////////////////////////////////
      // query for user permissions //
      ////////////////////////////////
      QueryOutput userQueryOutput = new QueryAction().execute(new QueryInput(Permission.TABLE_NAME)
         .withFilter(new QQueryFilter().withCriteria(UserPermissionInt.TABLE_NAME + ".userId", QCriteriaOperator.EQUALS, userId)));
      List<QRecord> userPermissions     = userQueryOutput.getRecords();
      Set<String>   permissionsFromUser = userPermissions.stream().map(r -> r.getValueString("name")).collect(Collectors.toSet());

      //////////////////////
      // union and return //
      //////////////////////
      permissionsFromRole.addAll(permissionsFromUser);
      return (permissionsFromRole);
   }



   /***************************************************************************
    **
    ***************************************************************************/
   public Set<String> getEffectivePermissionsForRoles(Set<Integer> roleIds) throws QException
   {
      if(CollectionUtils.nullSafeIsEmpty(roleIds))
      {
         return (Collections.emptySet());
      }

      return (new HashSet<>(cache().byRoles.getResultThrowing(new HashSet<>(roleIds), this::doGetEffectivePermissionsForRoles)
         .orElseThrow(() -> new QException("Could not get effective permissions for role ids: " + roleIds))));
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private Set<String> doGetEffectivePermissionsForRoles(Set<Integer> roleIds) throws QException
   {
      QInstance qInstance = QContext.getQInstance();

      ////////////////////////////////
      // query for role permissions //
      ////////////////////////////////
      QueryOutput roleQueryOutput = new QueryAction().execute(new QueryInput(Permission.TABLE_NAME)
         .withQueryJoin(new QueryJoin(RolePermissionInt.TABLE_NAME)
            .withBaseTableOrAlias(Permission.TABLE_NAME)
            .withJoinMetaData(qInstance.getJoin(QJoinMetaData.makeInferredJoinName(Permission.TABLE_NAME, RolePermissionInt.TABLE_NAME))))

         .withFilter(new QQueryFilter().withCriteria(RolePermissionInt.TABLE_NAME + ".roleId", QCriteriaOperator.IN, roleIds)));

      List<QRecord> rolePermissions     = roleQueryOutput.getRecords();
      Set<String>   permissionsFromRole = rolePermissions.stream().map(r -> r.getValueString("name")).collect(Collectors.toSet());

      //////////////////////
      // union and return //
      //////////////////////
      return (permissionsFromRole);
   }



   /***************************************************************************
    **
    ***************************************************************************/
   public Set<Integer> getRoleIdsForUser(Integer userId) throws QException
   {
      return (new HashSet<>(cache().memberships.getResultThrowing(userId, this::doGetRoleIdsForUser)
         .orElseThrow(() -> new QException("Could not get roles id for user " + userId))));
   }



   /***************************************************************************
    **
    ***************************************************************************/
   private Set<Integer> doGetRoleIdsForUser(Integer userId) throws QException
   {
      List<QRecord> records = QueryAction.execute(UserRoleInt.TABLE_NAME, new QQueryFilter(new QFilterCriteria("userId", QCriteriaOperator.EQUALS, userId)));
      return records.stream().map(r -> r.getValueInteger("roleId")).collect(Collectors.toSet());
   }

}
