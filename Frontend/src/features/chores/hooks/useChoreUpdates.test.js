import { renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { FakeStompClient, ReconnectionTimeMode } from '../../../test/FakeStompClient.js'
import { choreTopicOf, useChoreUpdates } from './useChoreUpdates.js'

const houseId = '6f1c2a54-3b7e-4d2a-9c1e-8a5b4f3d2e10'
const otherHouseId = '0b9e7d6c-5a4f-4e3d-8c2b-1a0f9e8d7c6b'

describe('useChoreUpdates', () => {
  it('open_samePageHost_connectsToWsOnThatHost', () => {
    renderHook(() => useChoreUpdates(houseId, vi.fn()))

    expect(FakeStompClient.latest().config.brokerURL).toBe(`ws://${window.location.host}/ws`)
    expect(FakeStompClient.latest().active).toBe(true)
  })

  it('open_heartbeats_sendsAndExpectsOneEvery10Seconds', () => {
    renderHook(() => useChoreUpdates(houseId, vi.fn()))

    const { config } = FakeStompClient.latest()
    expect(config.heartbeatOutgoing).toBe(10_000)
    expect(config.heartbeatIncoming).toBe(10_000)
  })

  it('open_connectionLost_retriesAfter1sDoublingUpTo30s', () => {
    renderHook(() => useChoreUpdates(houseId, vi.fn()))

    const { config } = FakeStompClient.latest()
    expect(config.reconnectDelay).toBe(1_000)
    expect(config.reconnectTimeMode).toBe(ReconnectionTimeMode.EXPONENTIAL)
    expect(config.maxReconnectDelay).toBe(30_000)
  })

  it('connect_firstTime_subscribesOnlyToOurHouseAndDoesNotReload', () => {
    const onChange = vi.fn()
    renderHook(() => useChoreUpdates(houseId, onChange))

    FakeStompClient.latest().connect()

    expect([...FakeStompClient.latest().subscriptions.keys()]).toEqual([choreTopicOf(houseId)])
    expect(onChange).not.toHaveBeenCalled()
  })

  it('receive_ourHouseChanged_callsOnChange', () => {
    const onChange = vi.fn()
    renderHook(() => useChoreUpdates(houseId, onChange))
    FakeStompClient.latest().connect()

    FakeStompClient.latest().receive(choreTopicOf(houseId), 'changed')

    expect(onChange).toHaveBeenCalledTimes(1)
  })

  it('connect_afterConnectionWasLost_subscribesAgainAndReloadsOnce', () => {
    const onChange = vi.fn()
    renderHook(() => useChoreUpdates(houseId, onChange))
    FakeStompClient.latest().connect()

    FakeStompClient.latest().connect()

    expect(onChange).toHaveBeenCalledTimes(1)
    FakeStompClient.latest().receive(choreTopicOf(houseId), 'changed')
    expect(onChange).toHaveBeenCalledTimes(2)
  })

  it('receive_afterOnChangeWasReplaced_callsTheNewOne', () => {
    const first = vi.fn()
    const second = vi.fn()
    const { rerender } = renderHook(({ onChange }) => useChoreUpdates(houseId, onChange), { initialProps: { onChange: first } })
    FakeStompClient.latest().connect()

    rerender({ onChange: second })
    FakeStompClient.latest().receive(choreTopicOf(houseId), 'changed')

    expect(first).not.toHaveBeenCalled()
    expect(second).toHaveBeenCalledTimes(1)
    expect(FakeStompClient.instances).toHaveLength(1)
  })

  it('rerender_otherHouse_disconnectsOldAndSubscribesToNewHouse', () => {
    const { rerender } = renderHook(({ id }) => useChoreUpdates(id, vi.fn()), { initialProps: { id: houseId } })
    const oldClient = FakeStompClient.latest()

    rerender({ id: otherHouseId })
    FakeStompClient.latest().connect()

    expect(oldClient.active).toBe(false)
    expect([...FakeStompClient.latest().subscriptions.keys()]).toEqual([choreTopicOf(otherHouseId)])
  })

  it('unmount_pageLeft_disconnectsAndStopsReconnecting', () => {
    const { unmount } = renderHook(() => useChoreUpdates(houseId, vi.fn()))

    unmount()

    expect(FakeStompClient.latest().active).toBe(false)
  })
})
