/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.davils.k3.client.objects

import com.davils.k3.client.internal.engine.ObjectDeletes
import com.davils.k3.client.internal.engine.ObjectListings
import com.davils.k3.client.internal.engine.ObjectReads
import com.davils.k3.client.internal.engine.ObjectWrites
import com.davils.k3.client.internal.execution.Executor
import com.davils.k3.core.contract.delete.DeleteResult
import com.davils.k3.core.contract.delete.ObjectIdentifier
import com.davils.k3.core.contract.multipart.CopiedObject
import com.davils.k3.core.failure.Failure
import com.davils.k3.core.model.BucketName
import com.davils.k3.core.model.ObjectKey
import com.davils.kore.core.outcome.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

/**
 * The objects of one bucket: write, read, test, delete, copy and list them.
 *
 * Every function is safe to call from several coroutines at once and returns its failure as a value. A call is
 * retried as [com.davils.k3.client.ResilienceConfiguration] describes when its safety allows it: reads always, writes
 * without a precondition and deletes when they are idempotent, a streamed upload only when it provably never reached
 * the server and a streamed read only before its content began.
 *
 * @property bucket the bucket.
 * @since 1.0.0
 */
public class Objects internal constructor(public val bucket: BucketName, executor: Executor) {
    private val writes = ObjectWrites(bucket, executor)

    private val reads = ObjectReads(bucket, executor)

    private val deletes = ObjectDeletes(bucket, executor)

    private val listings = ObjectListings(bucket, executor)

    /**
     * Writes the object [key] in one request; for objects larger than 5 GiB use a multipart upload. Every write
     * carries the checksum of [PutOptions.checksum], which S3 verifies before it keeps the object.
     *
     * @param key the key.
     * @param body the content.
     * @param options how the object is written.
     * @return what S3 answered, or the failure.
     * @since 1.0.0
     */
    public suspend fun put(
        key: ObjectKey,
        body: Body,
        options: PutOptions = PutOptions(),
    ): Outcome<PutResult, Failure> = writes.put(key, body, options)

    /**
     * Reads the object [key] whole into memory, at most `maxResponseBytes` of the client; a larger object fails with
     * `Failure.TooLarge`.
     *
     * @param key the key.
     * @param options how it is read.
     * @return the object, or the failure; a checksum that does not match fails with `Failure.ChecksumMismatch`.
     * @since 1.0.0
     */
    public suspend fun get(key: ObjectKey, options: GetOptions = GetOptions()): Outcome<StoredObject, Failure> =
        reads.get(key, options)

    /**
     * Reads the object [key] as a stream and hands its head and the flow of its content to [consume].
     *
     * The flow can be collected once, while [consume] runs. A full-object checksum is verified before the last chunk
     * is emitted; a mismatch or a broken connection ends the flow, and the read returns the failure. S3 declares the
     * length of every object; only the end of an answer that declares neither a length nor chunks, as a proxy in
     * between may send it, cannot be told from a broken connection. An exception of [consume] is rethrown.
     *
     * @param T the type of the result.
     * @param key the key.
     * @param options how it is read.
     * @param consume reads the head and the content.
     * @return the result of [consume], or the failure.
     * @since 1.0.0
     */
    public suspend fun <T> read(
        key: ObjectKey,
        options: GetOptions = GetOptions(),
        consume: suspend (ObjectHead, Flow<ByteString>) -> T,
    ): Outcome<T, Failure> = reads.read(key, options, consume)

    /**
     * Reads the head of the object [key].
     *
     * @param key the key.
     * @param options how it is read.
     * @return the head, or the failure; a missing object fails with a `Failure.Service` whose `isNotFound` is set.
     * @since 1.0.0
     */
    public suspend fun head(key: ObjectKey, options: GetOptions = GetOptions()): Outcome<ObjectHead, Failure> =
        reads.head(key, options)

    /**
     * Deletes the object [key], or one of its versions.
     *
     * @param key the key.
     * @param options how it is deleted.
     * @return what S3 answered, or the failure; S3 also answers success for a key that does not exist.
     * @since 1.0.0
     */
    public suspend fun delete(key: ObjectKey, options: DeleteOptions = DeleteOptions()): Outcome<Deletion, Failure> =
        deletes.delete(key, options)

    /**
     * Deletes up to 1000 objects in one request.
     *
     * @param objects the objects, 1 to 1000.
     * @param isQuiet whether S3 names only the objects it could not delete.
     * @return the objects S3 deleted and those it could not, or the failure; a list outside 1 to 1000 fails with
     *   `Failure.Refused` before anything is sent.
     * @since 1.0.0
     */
    public suspend fun deleteAll(
        objects: List<ObjectIdentifier>,
        isQuiet: Boolean = false,
    ): Outcome<DeleteResult, Failure> = deletes.deleteAll(objects, isQuiet)

    /**
     * Copies [source] to the object [key] of this bucket in one request, for sources up to 5 GiB. An error S3 reports
     * in an answer with status 200 is a failure.
     *
     * @param key the key of the copy.
     * @param source the object to copy.
     * @param options how it is copied.
     * @return what S3 answered, or the failure.
     * @since 1.0.0
     */
    public suspend fun copy(
        key: ObjectKey,
        source: CopySource,
        options: CopyOptions = CopyOptions(),
    ): Outcome<CopiedObject, Failure> = writes.copy(key, source, options)

    /**
     * Renames the object [source] to [key] within a directory bucket of S3 Express One Zone, in one atomic step. Other
     * buckets do not support it and answer with a failure. A rename is retried only when it provably never reached
     * S3, unless [RenameOptions.clientToken] makes repeating it harmless.
     *
     * @param key the new key.
     * @param source the key the object has now.
     * @param options the conditions on both keys and the client token.
     * @return nothing, or the failure.
     * @since 1.0.0
     */
    public suspend fun rename(
        key: ObjectKey,
        source: ObjectKey,
        options: RenameOptions = RenameOptions(),
    ): Outcome<Unit, Failure> = writes.rename(key, source, options)

    /**
     * Lists the objects, page by page as the flow is collected, in the order of their keys.
     *
     * @param options which objects.
     * @return the objects and common prefixes; a failure ends the flow as its last element.
     * @since 1.0.0
     */
    public fun list(options: ListOptions = ListOptions()): Flow<Outcome<ListEntry, Failure>> = listings.objects(options)

    /**
     * Lists the versions and delete markers, page by page as the flow is collected; within a page the versions come
     * before the delete markers and the common prefixes.
     *
     * @param options which objects.
     * @return the versions, delete markers and common prefixes; a failure ends the flow as its last element.
     * @since 1.0.0
     */
    public fun versions(options: ListOptions = ListOptions()): Flow<Outcome<VersionEntry, Failure>> =
        listings.versions(options)

    override fun toString(): String = "Objects(${bucket.value})"
}
