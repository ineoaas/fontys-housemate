import { Client, ReconnectionTimeMode } from '@stomp/stompjs'
import { useEffect, useRef } from 'react'

// Must match the backend
const HEARTBEAT_MS = 10_000
// Reconnect after 1s, 2s, 4s... up to 30s
const FIRST_RECONNECT_DELAY_MS = 1_000
const MAX_RECONNECT_DELAY_MS = 30_000

// Calls onChange when the backend sends a message to this topic
export function useTopicUpdates(topic, onChange) {
  // A ref, so a new onChange doesn't reconnect
  const onChangeRef = useRef(onChange)
  useEffect(() => {
    onChangeRef.current = onChange
  })

  useEffect(() => {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    let connectedBefore = false

    const client = new Client({
      brokerURL: `${protocol}//${window.location.host}/ws`,
      heartbeatIncoming: HEARTBEAT_MS,
      heartbeatOutgoing: HEARTBEAT_MS,
      reconnectDelay: FIRST_RECONNECT_DELAY_MS,
      reconnectTimeMode: ReconnectionTimeMode.EXPONENTIAL,
      maxReconnectDelay: MAX_RECONNECT_DELAY_MS,
      // Runs on every (re)connect
      onConnect: () => {
        // Subscriptions are lost when the connection drops
        client.subscribe(topic, () => onChangeRef.current())
        // Catch up on what we missed while offline
        if (connectedBefore) {
          onChangeRef.current()
        }
        connectedBefore = true
      },
    })
    client.activate()

    return () => {
      void client.deactivate()
    }
  }, [topic])
}
