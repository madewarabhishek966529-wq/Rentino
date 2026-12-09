import fetch from 'node-fetch';

async function testAPI() {
  console.log('Testing Rentigo API...\n');

  // Test 1: Register
  try {
    const res = await fetch('http://localhost:5000/api/v1/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ fullName: 'John Doe', email: 'john@example.com', password: 'password123', phone: '+1234567890' })
    });
    const data = await res.json();
    console.log('1. Register:', res.status, data.success ? 'SUCCESS' : 'FAILED', data.error ? `: ${data.error.message}` : '');
  } catch (err) {
    console.log('1. Register: ERROR', err.message);
  }

  // Test 2: Login
  try {
    const res = await fetch('http://localhost:5000/api/v1/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'john@example.com', password: 'password123' })
    });
    const data = await res.json();
    console.log('2. Login:', res.status, data.success ? 'SUCCESS' : 'FAILED', data.error ? `: ${data.error.message}` : '');
    if (data.tokens) {
      localStorage.accessToken = data.tokens.accessToken;
      localStorage.refreshToken = data.tokens.refreshToken;
      console.log('   Tokens received');
    }
  } catch (err) {
    console.log('2. Login: ERROR', err.message);
  }

  console.log('\nAPI test completed.');
}

testAPI();