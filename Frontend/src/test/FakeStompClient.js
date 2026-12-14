// Replaces @stomp/stompjs in tests; connect() and receive() play the backend
export class FakeStompClient {
  static instances = []

  constructor(config) {
    this.config = config
    this.active = false
    this.subscriptions = new Map()
    FakeStompClient.instances.push(this)
  }

  static latest() {
    return FakeStompClient.instances.at(-1)
  }

  activate() {
    this.active = true
  }

  deactivate() {
    this.active = false
    return Promise.resolve()
  }

  subscribe(destination, callback) {
    this.subscriptions.set(destination, callback)
    return { unsubscribe: () => this.subscriptions.delete(destination) }
  }

  connect() {
    // A new connection starts without subscriptions
    this.subscriptions.clear()
    this.config.onConnect?.({})
  }

  receive(destination, body) {
    this.subscriptions.get(destination)?.({ body })
  }
}

export const ReconnectionTimeMode = { LINEAR: 0, EXPONENTIAL: 1 }
