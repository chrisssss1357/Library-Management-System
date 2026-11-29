import React, { useState } from 'react';
import { useEffect } from 'react';
import { useSelector, useDispatch } from 'react-redux';
import { setCredentials  } from '../store/features/auth/authSlice';
import {
  TextField,
  Button,
  Avatar,
  Chip,
  Card,
  CardContent,
  IconButton,
  Snackbar,
  Alert,
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
} from '@mui/material';
import EditIcon from '@mui/icons-material/Edit';
import PhotoCameraIcon from '@mui/icons-material/PhotoCamera';
import EmailIcon from '@mui/icons-material/Email';
import PhoneIcon from '@mui/icons-material/Phone';
import BadgeIcon from '@mui/icons-material/Badge';
import CakeIcon from '@mui/icons-material/Cake';
import LocationOnIcon from '@mui/icons-material/LocationOn';
import VerifiedIcon from '@mui/icons-material/Verified';
import AutoAwesomeIcon from '@mui/icons-material/AutoAwesome';
import LocalLibraryIcon from '@mui/icons-material/LocalLibrary';
import EmojiEventsIcon from '@mui/icons-material/EmojiEvents';
import Layout from '../components/layout/Layout';


const ProfilePage = () => {
  const { user } = useSelector((state) => state.auth);

  const [isEditing, setIsEditing] = useState(false);
  const [avatarDialogOpen, setAvatarDialogOpen] = useState(false);
  const [snackbar, setSnackbar] = useState({ open: false, message: '', severity: 'success' });

  const [formData, setFormData] = useState({
    fullName: '',
    email: '',
    phone: '',
    dateOfBirth: '',
    address: '',
    bio: '',
    profileImage: ''
  });

  const [avatar, setAvatar] = useState('');

  useEffect(() => {
  if (user && !isEditing) {
    const localData = JSON.parse(localStorage.getItem('localProfileData')) || {};
    const localAvatar = localStorage.getItem('localProfileImage');

    setFormData({
      fullName: user.fullName || '',
      email: user.email || '',
      phone: user.phone || '',
      dateOfBirth: localData.dateOfBirth || '',
      address: localData.address || '',
      bio: localData.bio || ''
    });

    setAvatar(localAvatar || user.profileImage || '');
  }
}, [user, isEditing]);

  const handleChange = (e) => {
  const { name, value } = e.target;

  setFormData((prev) => {
    const newForm = { ...prev, [name]: value };

    const localData = {
      dateOfBirth: newForm.dateOfBirth,
      address: newForm.address,
      bio: newForm.bio
    };
    localStorage.setItem('localProfileData', JSON.stringify(localData));

    return newForm;
  });
};

  const dispatch = useDispatch();

  const handleSave = async () => {
  try {
    const token = localStorage.getItem("token");

    const localData = {
      dateOfBirth: formData.dateOfBirth,
      address: formData.address,
      bio: formData.bio
    };
    localStorage.setItem('localProfileData', JSON.stringify(localData));
    localStorage.setItem('localProfileImage', avatar);

    const payload = {
      fullName: formData.fullName,
      email: formData.email,
      phone: formData.phone,
      profileImage: avatar
    };

    const response = await fetch("http://localhost:5000/api/users/profile", {
      method: "PATCH",
      headers: {
        "Content-Type": "application/json",
        "Authorization": `Bearer ${token}`,
      },
      body: JSON.stringify(payload),
    });

    if (!response.ok) throw new Error("Failed to update profile");

    const updatedUserFromBackend = await response.json();

    const combinedUser = {
      ...updatedUserFromBackend,
      ...localData
    };

    dispatch(setCredentials({ user: combinedUser, token }));
    setFormData(combinedUser); 
    setIsEditing(false);
    showSnackbar("Profile updated successfully!", "success");
  } catch (error) {
    console.error(error);
    showSnackbar("Error updating profile", "error");
  }
};

  const handleCancel = () => {
  if (user) {
    setFormData({
      fullName: user.fullName || '',
      email: user.email || '',
      phone: user.phone || '',
      dateOfBirth: user.dateOfBirth || '',
      address: user.address || '',
      bio: user.bio || '',
    });
  }
  setIsEditing(false);
};

  const handleAvatarUpload = (event) => {
  const file = event.target.files[0];
  if (file) {
    const reader = new FileReader();
    reader.onloadend = () => {
      const base64Image = reader.result;
      setAvatar(base64Image);
      localStorage.setItem('localProfileImage', base64Image);
      showSnackbar('Avatar saved!', 'success');
    };
    reader.readAsDataURL(file);
  }
};

  const showSnackbar = (message, severity = 'success') => {
    setSnackbar({ open: true, message, severity });
  };

  const handleCloseSnackbar = () => {
    setSnackbar({ ...snackbar, open: false });
  };

  const getMembershipColor = (tier) => {
    switch (tier) {
      case 'Gold':
        return '#F59E0B';
      case 'Silver':
        return '#9CA3AF';
      case 'Bronze':
        return '#CD7F32';
      default:
        return '#347f85';
    }
  };

  return (
    <Layout>
      <div className="min-h-screen bg-gradient-to-br from-indigo-50 via-white to-purple-50 py-8">
        <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8">
          {/* Header */}
          <div className="mb-8 animate-fade-in-up">
            <h1 className="text-4xl font-bold text-gray-900 mb-2">
              My{' '}
              <span className="bg-gradient-to-r from-indigo-600 to-purple-600 bg-clip-text text-transparent">
                Profile
              </span>
            </h1>
            <p className="text-lg text-gray-600">Manage your account information and preferences</p>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
            {/* Left Sidebar - Avatar and Stats */}
            <div className="lg:col-span-1 space-y-6">
              {/* Avatar Card */}
              <Card className="animate-fade-in-up">
                <CardContent className="text-center p-8">
                  <div className="relative inline-block mb-4">
                    <Avatar
                      src={avatar || undefined}
                      sx={{
                        width: 120,
                        height: 120,
                        bgcolor: '#878787',
                        fontSize: '3rem',
                        fontWeight: 'bold',
                        margin: '0 auto',
                      }}
                    >
                      {!avatar && formData.fullName.charAt(0).toUpperCase()}
                    </Avatar>
                    <IconButton
                      onClick={() => setAvatarDialogOpen(true)}
                      sx={{
                        position: 'absolute',
                        bottom: 0,
                        right: 0,
                        bgcolor: '#347f85',
                        color: 'white',
                        '&:hover': { bgcolor: '#347f85' },
                      }}
                      size="small"
                    >
                      <PhotoCameraIcon fontSize="small" />
                    </IconButton>
                  </div>

                  <h3 className="text-2xl font-bold text-gray-900 mb-1">
                    {formData.fullName}
                  </h3>
                  <p className="text-gray-600 mb-4">{formData.email}</p>
                </CardContent>
              </Card>
            </div>

            {/* Right Content - Profile Form and Achievements */}
            <div className="lg:col-span-2 space-y-6">
              {/* Profile Information Card */}
              <Card className="animate-fade-in-up animation-delay-400">
                <CardContent className="p-8">
                  <div className="flex items-center justify-between mb-6">
                    <h3 className="text-2xl font-bold text-gray-900">
                      Profile Information
                    </h3>
                    {!isEditing ? (
                      <Button
                        startIcon={<EditIcon />}
                        onClick={() => setIsEditing(true)}
                        sx={{ color: '#347f85', fontWeight: 600 }}
                      >
                        Edit Profile
                      </Button>
                    ) : (
                      <div className="flex space-x-2">
                        <Button onClick={handleCancel} variant="outlined">
                          Cancel
                        </Button>
                        <Button
                          onClick={handleSave}
                          variant="contained"
                          sx={{ bgcolor: '#347f85' }}
                        >
                          Save Changes
                        </Button>
                      </div>
                    )}
                  </div>

                  <div className="space-y-6">
                    {/* Full Name */}
                    <div>
                      <label className="flex items-center space-x-2 text-gray-700 font-medium mb-2">
                        <BadgeIcon sx={{ fontSize: 20 }} />
                        <span>Full Name</span>
                      </label>
                      <TextField
                        fullWidth
                        name="fullName"
                        value={formData.fullName}
                        onChange={handleChange}
                        disabled={!isEditing}
                        sx={{
                          '& .MuiOutlinedInput-root': {
                            '&:hover fieldset': {
                              borderColor: '#347f85',
                            },
                            '&.Mui-focused fieldset': {
                              borderColor: '#347f85',
                            },
                          },
                        }}
                      />
                    </div>

                    {/* Email */}
                    <div>
                      <label className="flex items-center space-x-2 text-gray-700 font-medium mb-2">
                        <EmailIcon sx={{ fontSize: 20 }} />
                        <span>Email Address</span>
                      </label>
                      <TextField
                        fullWidth
                        name="email"
                        type="email"
                        value={formData.email}
                        onChange={handleChange}
                        disabled={!isEditing}
                        sx={{
                          '& .MuiOutlinedInput-root': {
                            '&:hover fieldset': {
                              borderColor: '#347f85',
                            },
                            '&.Mui-focused fieldset': {
                              borderColor: '#347f85',
                            },
                          },
                        }}
                      />
                    </div>

                    {/* Phone */}
                    <div>
                      <label className="flex items-center space-x-2 text-gray-700 font-medium mb-2">
                        <PhoneIcon sx={{ fontSize: 20 }} />
                        <span>Phone Number</span>
                      </label>
                      <TextField
                        fullWidth
                        name="phone"
                        value={formData.phone}
                        onChange={handleChange}
                        disabled={!isEditing}
                        sx={{
                          '& .MuiOutlinedInput-root': {
                            '&:hover fieldset': {
                              borderColor: '#347f85',
                            },
                            '&.Mui-focused fieldset': {
                              borderColor: '#347f85',
                            },
                          },
                        }}
                      />
                    </div>

                    {/* Date of Birth */}
                    <div>
                      <label className="flex items-center space-x-2 text-gray-700 font-medium mb-2">
                        <CakeIcon sx={{ fontSize: 20 }} />
                        <span>Date of Birth</span>
                      </label>
                      <TextField
                        fullWidth
                        name="dateOfBirth"
                        type="date"
                        value={formData.dateOfBirth}
                        onChange={handleChange}
                        disabled={!isEditing}
                        sx={{
                          '& .MuiOutlinedInput-root': {
                            '&:hover fieldset': {
                              borderColor: '#347f85',
                            },
                            '&.Mui-focused fieldset': {
                              borderColor: '#347f85',
                            },
                          },
                        }}
                      />
                    </div>

                    {/* Address */}
                    <div>
                      <label className="flex items-center space-x-2 text-gray-700 font-medium mb-2">
                        <LocationOnIcon sx={{ fontSize: 20 }} />
                        <span>Address</span>
                      </label>
                      <TextField
                        fullWidth
                        name="address"
                        value={formData.address}
                        onChange={handleChange}
                        disabled={!isEditing}
                        multiline
                        rows={2}
                        sx={{
                          '& .MuiOutlinedInput-root': {
                            '&:hover fieldset': {
                              borderColor: '#347f85',
                            },
                            '&.Mui-focused fieldset': {
                              borderColor: '#347f85',
                            },
                          },
                        }}
                      />
                    </div>

                    {/* Bio */}
                    <div>
                      <label className="text-gray-700 font-medium mb-2 block">
                        Bio
                      </label>
                      <TextField
                        fullWidth
                        name="bio"
                        value={formData.bio}
                        onChange={handleChange}
                        disabled={!isEditing}
                        multiline
                        rows={3}
                        placeholder="Tell us about yourself..."
                        sx={{
                          '& .MuiOutlinedInput-root': {
                            '&:hover fieldset': {
                              borderColor: '#347f85',
                            },
                            '&.Mui-focused fieldset': {
                              borderColor: '#347f85',
                            },
                          },
                        }}
                      />
                    </div>
                  </div>
                </CardContent>
              </Card>
            </div>
          </div>
        </div>
      </div>

      {/* Avatar Upload Dialog */}
      <Dialog
        open={avatarDialogOpen}
        onClose={() => setAvatarDialogOpen(false)}
        PaperProps={{ sx: { borderRadius: 2 } }}
      >
        <DialogTitle>Update Profile Picture</DialogTitle>
        <DialogContent>
          <div className="text-center py-4">
            <input
              accept="image/*"
              style={{ display: 'none' }}
              id="avatar-upload"
              type="file"
              onChange={handleAvatarUpload}
            />
            <label htmlFor="avatar-upload">
              <Button
                variant="contained"
                component="span"
                startIcon={<PhotoCameraIcon />}
                sx={{ bgcolor: '#347f85' }}
              >
                Choose Photo
              </Button>
            </label>
            <p className="text-sm text-gray-600 mt-4">
              Recommended: Square image, at least 400x400px
            </p>
          </div>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setAvatarDialogOpen(false)}>Cancel</Button>
        </DialogActions>
      </Dialog>

      {/* Snackbar */}
      <Snackbar
        open={snackbar.open}
        autoHideDuration={4000}
        onClose={handleCloseSnackbar}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
      >
        <Alert
          onClose={handleCloseSnackbar}
          severity={snackbar.severity}
          sx={{ width: '100%' }}
        >
          {snackbar.message}
        </Alert>
      </Snackbar>
    </Layout>
  );
};

export default ProfilePage;